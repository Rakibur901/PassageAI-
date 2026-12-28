package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.FieldChange;
import com.PassageAI.backend.dto.HospitalRequest;
import com.PassageAI.backend.dto.OccupationRequest;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ReferenceLabel;
import com.PassageAI.backend.dto.ScholarshipRequest;
import com.PassageAI.backend.dto.UniversityRequest;
import com.PassageAI.backend.dto.VisaRequirementRequest;
import com.PassageAI.backend.entity.BaseEntity;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.repository.HospitalRepository;
import com.PassageAI.backend.repository.OccupationRepository;
import com.PassageAI.backend.repository.ScholarshipRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Connects a collected JSON record to the matching admin request, so F23 reuses
 * the validation and the create/update rules of {@link AdminReferenceService}
 * for every data type instead of having its own. F24 uses it to list and name
 * records of any type.
 */
@Component
public class ReferenceCatalog {

    /** A source cannot know our ids, so it is never allowed to send one. */
    private static final Set<String> IGNORED_FIELDS = Set.of("universityId");

    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final Map<ReferenceDataType, Entry<?>> entries =
            new EnumMap<>(ReferenceDataType.class);

    public ReferenceCatalog(AdminReferenceService admin,
                            UniversityRepository universities,
                            ScholarshipRepository scholarships,
                            OccupationRepository occupations,
                            HospitalRepository hospitals,
                            VisaRequirementRepository visaRequirements,
                            ObjectMapper objectMapper,
                            Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
        entries.put(ReferenceDataType.UNIVERSITY, new Entry<>(
                UniversityRequest.class, "name", "country",
                universities::findFirstByNameIgnoreCaseAndCountryIgnoreCase,
                admin::listUniversities,
                admin::getUniversity,
                request -> admin.createUniversity(request).id(), admin::updateUniversity));
        entries.put(ReferenceDataType.SCHOLARSHIP, new Entry<>(
                ScholarshipRequest.class, "name", "provider",
                scholarships::findFirstByNameIgnoreCaseAndProviderIgnoreCase,
                admin::listScholarships,
                admin::getScholarship,
                request -> admin.createScholarship(request).id(), admin::updateScholarship));
        entries.put(ReferenceDataType.OCCUPATION, new Entry<>(
                OccupationRequest.class, "title", "country",
                occupations::findFirstByTitleIgnoreCaseAndCountryIgnoreCase,
                admin::listOccupations,
                admin::getOccupation,
                request -> admin.createOccupation(request).id(), admin::updateOccupation));
        entries.put(ReferenceDataType.HOSPITAL, new Entry<>(
                HospitalRequest.class, "name", "city",
                hospitals::findFirstByNameIgnoreCaseAndCityIgnoreCase,
                admin::listHospitals,
                admin::getHospital,
                request -> admin.createHospital(request).id(), admin::updateHospital));
        entries.put(ReferenceDataType.VISA_REQUIREMENT, new Entry<>(
                VisaRequirementRequest.class, "country", "visaType",
                visaRequirements::findFirstByCountryIgnoreCaseAndVisaTypeIgnoreCase,
                admin::listVisaRequirements,
                admin::getVisaRequirement,
                request -> admin.createVisaRequirement(request).id(),
                admin::updateVisaRequirement));
    }

    /**
     * Keeps the known, filled-in fields of a raw record. Empty when it has no
     * usable natural key.
     */
    public Optional<CollectedRecord> read(ReferenceDataType type, JsonNode raw) {
        Entry<?> entry = entries.get(type);
        ObjectNode fields = objectMapper.createObjectNode();
        for (String field : entry.fields()) {
            JsonNode value = raw.get(field);
            if (value != null && !value.isNull()) {
                fields.set(field, value);
            }
        }
        String first = text(fields.get(entry.firstKey()));
        String second = text(fields.get(entry.secondKey()));
        if (first == null || first.isBlank() || second == null || second.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new CollectedRecord(
                (first.trim() + "|" + second.trim()).toLowerCase(Locale.ROOT),
                first.trim() + ", " + second.trim(),
                fields.toString()));
    }

    /** Compares a collected payload with the live record it matches, if any. */
    public Proposal compare(ReferenceDataType type, String payload) {
        return entries.get(type).compare((ObjectNode) objectMapper.readTree(payload));
    }

    /** Writes the payload to the live tables and returns the record's id. */
    public UUID apply(ReferenceDataType type, String payload) {
        return entries.get(type).apply((ObjectNode) objectMapper.readTree(payload));
    }

    /** One page of live records of a type, optionally filtered by {@code q}. */
    public PageResponse<ReferenceLabel> list(ReferenceDataType type, int page, int size,
                                             String q) {
        Entry<?> entry = entries.get(type);
        PageResponse<?> records = entry.list.fetch(page, size, q);
        return new PageResponse<>(
                records.content().stream().map(entry::label).toList(),
                records.page(), records.size(), records.totalItems(),
                records.totalPages(), records.first(), records.last());
    }

    /** Names one live record, or throws a 404 when it does not exist. */
    public ReferenceLabel get(ReferenceDataType type, UUID id) {
        Entry<?> entry = entries.get(type);
        return entry.label(entry.current.apply(id));
    }

    @FunctionalInterface
    private interface Lister {
        PageResponse<?> fetch(int page, int size, String q);
    }

    /** A record read from a source, before it is compared with live data. */
    public record CollectedRecord(String key, String label, String payload) {
    }

    /** {@code problem} is null when the record can be applied. */
    public record Proposal(boolean newRecord, List<FieldChange> changes, String problem) {
    }

    private final class Entry<Q> {

        private final Class<Q> requestType;
        private final String firstKey;
        private final String secondKey;
        private final BiFunction<String, String, Optional<? extends BaseEntity>> find;
        private final Lister list;
        private final Function<UUID, Object> current;
        private final Function<Q, UUID> create;
        private final BiConsumer<UUID, Q> update;

        private Entry(Class<Q> requestType, String firstKey, String secondKey,
                      BiFunction<String, String, Optional<? extends BaseEntity>> find,
                      Lister list,
                      Function<UUID, Object> current,
                      Function<Q, UUID> create, BiConsumer<UUID, Q> update) {
            this.requestType = requestType;
            this.firstKey = firstKey;
            this.secondKey = secondKey;
            this.find = find;
            this.list = list;
            this.current = current;
            this.create = create;
            this.update = update;
        }

        private ReferenceLabel label(Object response) {
            JsonNode live = objectMapper.valueToTree(response);
            return new ReferenceLabel(UUID.fromString(live.get("id").asString()),
                    text(live.get(firstKey)) + ", " + text(live.get(secondKey)));
        }

        private String firstKey() {
            return firstKey;
        }

        private String secondKey() {
            return secondKey;
        }

        private List<String> fields() {
            List<String> names = new ArrayList<>();
            for (RecordComponent component : requestType.getRecordComponents()) {
                if (!IGNORED_FIELDS.contains(component.getName())) {
                    names.add(component.getName());
                }
            }
            return names;
        }

        private Proposal compare(ObjectNode payload) {
            Optional<UUID> targetId = target(payload);
            JsonNode live = live(targetId);
            Q request;
            try {
                request = merge(live, payload);
            } catch (JacksonException exception) {
                return new Proposal(targetId.isEmpty(), List.of(),
                        "The record has a value of the wrong type.");
            }
            String problem = problemWith(request);
            JsonNode proposed = objectMapper.valueToTree(request);
            List<FieldChange> changes = new ArrayList<>();
            for (String field : fields()) {
                if (payload.has(field) && !same(live.get(field), proposed.get(field))) {
                    changes.add(new FieldChange(field,
                            text(live.get(field)), text(proposed.get(field))));
                }
            }
            return new Proposal(targetId.isEmpty(), changes, problem);
        }

        private UUID apply(ObjectNode payload) {
            Optional<UUID> targetId = target(payload);
            Q request;
            try {
                request = merge(live(targetId), payload);
            } catch (JacksonException exception) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "The record has a value of the wrong type.");
            }
            String problem = problemWith(request);
            if (problem != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, problem);
            }
            if (targetId.isPresent()) {
                update.accept(targetId.get(), request);
                return targetId.get();
            }
            return create.apply(request);
        }

        private Optional<UUID> target(ObjectNode payload) {
            return find.apply(text(payload.get(firstKey)).trim(),
                            text(payload.get(secondKey)).trim())
                    .map(BaseEntity::getId);
        }

        private JsonNode live(Optional<UUID> targetId) {
            return targetId.<JsonNode>map(id -> objectMapper.valueToTree(current.apply(id)))
                    .orElseGet(objectMapper::createObjectNode);
        }

        /**
         * Live values first, then the source's values on top. A matched record
         * keeps its own key fields, so a feed that writes them in another case
         * does not rename it.
         */
        private Q merge(JsonNode live, ObjectNode payload) {
            ObjectNode merged = objectMapper.createObjectNode();
            for (RecordComponent component : requestType.getRecordComponents()) {
                String field = component.getName();
                boolean keepLive = live.hasNonNull(field)
                        && (field.equals(firstKey) || field.equals(secondKey));
                JsonNode value = payload.has(field) && !keepLive
                        ? payload.get(field) : live.get(field);
                if (value != null) {
                    merged.set(field, value);
                } else if (component.getType() == boolean.class) {
                    merged.put(field, false);
                }
            }
            return objectMapper.treeToValue(merged, requestType);
        }

        private String problemWith(Q request) {
            Set<ConstraintViolation<Q>> violations = validator.validate(request);
            return violations.isEmpty() ? null : violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining(". ", "", "."));
        }
    }

    private static boolean same(JsonNode live, JsonNode proposed) {
        String left = text(live);
        String right = text(proposed);
        if (left == null || right == null) {
            return left == null && right == null;
        }
        if (live.isNumber() && proposed.isNumber()) {
            return live.decimalValue().compareTo(proposed.decimalValue()) == 0;
        }
        if (live.isArray() && proposed.isArray()) {
            return items(live).equals(items(proposed));
        }
        return left.equals(right);
    }

    private static Set<String> items(JsonNode array) {
        Set<String> values = new HashSet<>();
        array.forEach(item -> values.add(item.asString()));
        return values;
    }

    /** Readable value for the review screen; null for nothing. */
    private static String text(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isArray()) {
            List<String> values = new ArrayList<>();
            value.forEach(item -> values.add(item.asString()));
            return values.isEmpty() ? null : String.join(", ", values);
        }
        if (value.isNumber()) {
            return value.decimalValue().stripTrailingZeros().toPlainString();
        }
        return value.isValueNode() ? value.asString() : value.toString();
    }
}
