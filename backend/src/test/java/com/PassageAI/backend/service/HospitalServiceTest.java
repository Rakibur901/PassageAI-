package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.PassageAI.backend.dto.DepartmentResponse;
import com.PassageAI.backend.dto.HospitalDetailResponse;
import com.PassageAI.backend.dto.HospitalFiltersResponse;
import com.PassageAI.backend.dto.HospitalSummaryResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.entity.Department;
import com.PassageAI.backend.entity.Hospital;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.DepartmentRepository;
import com.PassageAI.backend.repository.HospitalRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class HospitalServiceTest {

    @Mock
    private HospitalRepository hospitalRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private HospitalService hospitalService;

    @Test
    void searchTreatsBlankFiltersAsMissing() {
        when(hospitalRepository.search(isNull(), isNull(), isNull(), isNull(), isNull(),
                any(Pageable.class))).thenReturn(Page.empty());

        hospitalService.search(0, 12, "  ", "  ", "  ", "  ", "  ");

        verify(hospitalRepository).search(isNull(), isNull(), isNull(), isNull(), isNull(),
                any(Pageable.class));
    }

    @Test
    void searchPassesTrimmedFiltersAndSortsByName() {
        when(hospitalRepository.search(eq("clinic"), eq("Canada"), eq("Toronto"),
                eq("Cardiology"), eq("MRI"), any(Pageable.class))).thenReturn(Page.empty());

        hospitalService.search(0, 12, " clinic ", " Canada ", " Toronto ",
                " Cardiology ", " MRI ");

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(hospitalRepository).search(eq("clinic"), eq("Canada"), eq("Toronto"),
                eq("Cardiology"), eq("MRI"), pageable.capture());
        Sort.Order name = pageable.getValue().getSort().getOrderFor("name");
        assertThat(name).isNotNull().matches(Sort.Order::isAscending);
    }

    @Test
    void searchAddsDepartmentCounts() {
        Hospital first = hospital("Mayo Clinic");
        Hospital second = hospital("Cleveland Clinic");
        Pageable pageable = Pageable.ofSize(12);
        when(hospitalRepository.search(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(second, first), pageable, 2));
        when(departmentRepository.countByHospitalIds(anyCollection())).thenReturn(List.of(
                count(first.getId(), 2L)));

        PageResponse<HospitalSummaryResponse> result =
                hospitalService.search(0, 12, null, null, null, null, null);

        assertThat(result.content()).extracting(HospitalSummaryResponse::name)
                .containsExactly("Cleveland Clinic", "Mayo Clinic");
        assertThat(result.content().get(0).departmentCount()).isZero();
        assertThat(result.content().get(1).departmentCount()).isEqualTo(2);
    }

    @Test
    void detailReturns404WhenTheHospitalDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(hospitalRepository.findById(id)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> hospitalService.detail(id));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(exception.getMessage()).isEqualTo("Hospital not found");
    }

    @Test
    void detailListsDepartmentsWithTheirHospital() {
        UUID hospitalId = UUID.randomUUID();
        Hospital hospital = hospital("Toronto General Hospital");
        ReflectionTestUtils.setField(hospital, "id", hospitalId);
        when(hospitalRepository.findById(hospitalId)).thenReturn(Optional.of(hospital));
        when(departmentRepository.findByHospitalIdOrderByNameAsc(hospitalId))
                .thenReturn(List.of(
                        department(hospital, "Nephrology"),
                        department(hospital, "Transplant Surgery")));

        HospitalDetailResponse detail = hospitalService.detail(hospitalId);

        assertThat(detail.name()).isEqualTo("Toronto General Hospital");
        assertThat(detail.departments()).extracting(DepartmentResponse::name)
                .containsExactly("Nephrology", "Transplant Surgery");
        assertThat(detail.departments()).extracting(DepartmentResponse::hospitalName)
                .containsOnly("Toronto General Hospital");
    }

    @Test
    void compareRejectsFewerThanTwoDepartments() {
        ApiException exception = assertThrows(ApiException.class,
                () -> hospitalService.compareDepartments(List.of(UUID.randomUUID())));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(exception.getMessage()).contains("between 2 and 4");
        verifyNoInteractions(departmentRepository);
    }

    @Test
    void compareRejectsMoreThanFourDepartments() {
        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID());

        assertThrows(ApiException.class, () -> hospitalService.compareDepartments(ids));
        verifyNoInteractions(departmentRepository);
    }

    @Test
    void compareRejectsNullIds() {
        assertThatThrownBy(() -> hospitalService.compareDepartments(null))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(departmentRepository);
    }

    @Test
    void compareDedupesAndPreservesRequestOrder() {
        Hospital hospital = hospital("Mayo Clinic");
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        Department cardiology = department(hospital, "Cardiology");
        Department neurology = department(hospital, "Neurology");
        ReflectionTestUtils.setField(cardiology, "id", firstId);
        ReflectionTestUtils.setField(neurology, "id", secondId);
        when(departmentRepository.findAllById(List.of(secondId, firstId)))
                .thenReturn(List.of(cardiology, neurology));

        List<DepartmentResponse> result =
                hospitalService.compareDepartments(List.of(secondId, firstId, secondId));

        assertThat(result).extracting(DepartmentResponse::name)
                .containsExactly("Neurology", "Cardiology");
    }

    @Test
    void compareReturns404WhenADepartmentIsMissing() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        Department cardiology = department(hospital("Mayo Clinic"), "Cardiology");
        ReflectionTestUtils.setField(cardiology, "id", firstId);
        when(departmentRepository.findAllById(List.of(firstId, secondId)))
                .thenReturn(List.of(cardiology));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> hospitalService.compareDepartments(List.of(firstId, secondId)));

        assertThat(exception.getMessage()).contains("not found");
    }

    @Test
    void filtersComeStraightFromTheCatalog() {
        when(hospitalRepository.findDistinctCountries())
                .thenReturn(List.of("Australia", "Canada"));
        when(hospitalRepository.findDistinctCities())
                .thenReturn(List.of("Melbourne", "Toronto"));
        when(departmentRepository.findDistinctNames())
                .thenReturn(List.of("Cardiology", "Neurology"));

        HospitalFiltersResponse filters = hospitalService.filters();

        assertThat(filters.countries()).containsExactly("Australia", "Canada");
        assertThat(filters.cities()).containsExactly("Melbourne", "Toronto");
        assertThat(filters.departments()).containsExactly("Cardiology", "Neurology");
    }

    private static Hospital hospital(String name) {
        Hospital hospital = new Hospital(name, "Canada", "Toronto", "1 Hospital Road",
                "https://example.org");
        ReflectionTestUtils.setField(hospital, "id", UUID.randomUUID());
        return hospital;
    }

    private static Department department(Hospital hospital, String name) {
        Department department = new Department(hospital, name, "Description",
                "Service A, Service B");
        ReflectionTestUtils.setField(department, "id", UUID.randomUUID());
        return department;
    }

    private static DepartmentRepository.DepartmentCount count(UUID hospitalId, long total) {
        return new DepartmentRepository.DepartmentCount() {
            @Override
            public UUID getHospitalId() {
                return hospitalId;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
