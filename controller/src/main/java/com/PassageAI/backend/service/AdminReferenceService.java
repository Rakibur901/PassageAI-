package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.AdminStatsResponse;
import com.PassageAI.backend.dto.DepartmentRequest;
import com.PassageAI.backend.dto.DepartmentResponse;
import com.PassageAI.backend.dto.HospitalRequest;
import com.PassageAI.backend.dto.HospitalResponse;
import com.PassageAI.backend.dto.OccupationRequest;
import com.PassageAI.backend.dto.OccupationResponse;
import com.PassageAI.backend.dto.PageResponse;
import com.PassageAI.backend.dto.ProgramRequest;
import com.PassageAI.backend.dto.ProgramResponse;
import com.PassageAI.backend.dto.ScholarshipRequest;
import com.PassageAI.backend.dto.ScholarshipResponse;
import com.PassageAI.backend.dto.UniversityRequest;
import com.PassageAI.backend.dto.UniversityResponse;
import com.PassageAI.backend.dto.VisaRequirementRequest;
import com.PassageAI.backend.dto.VisaRequirementResponse;
import com.PassageAI.backend.entity.Department;
import com.PassageAI.backend.entity.Hospital;
import com.PassageAI.backend.entity.Occupation;
import com.PassageAI.backend.entity.Program;
import com.PassageAI.backend.entity.ReferenceDataType;
import com.PassageAI.backend.entity.Scholarship;
import com.PassageAI.backend.entity.University;
import com.PassageAI.backend.entity.VisaRequirement;
import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.DepartmentRepository;
import com.PassageAI.backend.repository.HospitalRepository;
import com.PassageAI.backend.repository.OccupationRepository;
import com.PassageAI.backend.repository.ProgramRepository;
import com.PassageAI.backend.repository.ScholarshipRepository;
import com.PassageAI.backend.repository.UniversityRepository;
import com.PassageAI.backend.repository.VerificationRecordRepository;
import com.PassageAI.backend.repository.VisaRequirementRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin CRUD for the reference catalog. Duplicate unique keys are translated to
 * 409 by {@code GlobalExceptionHandler}; this service handles missing rows and
 * cross-field rules.
 */
@Service
public class AdminReferenceService {

    private final UniversityRepository universityRepository;
    private final ProgramRepository programRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final OccupationRepository occupationRepository;
    private final HospitalRepository hospitalRepository;
    private final DepartmentRepository departmentRepository;
    private final VisaRequirementRepository visaRequirementRepository;
    private final VerificationRecordRepository verificationRepository;

    public AdminReferenceService(UniversityRepository universityRepository,
                                 ProgramRepository programRepository,
                                 ScholarshipRepository scholarshipRepository,
                                 OccupationRepository occupationRepository,
                                 HospitalRepository hospitalRepository,
                                 DepartmentRepository departmentRepository,
                                 VisaRequirementRepository visaRequirementRepository,
                                 VerificationRecordRepository verificationRepository) {
        this.universityRepository = universityRepository;
        this.programRepository = programRepository;
        this.scholarshipRepository = scholarshipRepository;
        this.occupationRepository = occupationRepository;
        this.hospitalRepository = hospitalRepository;
        this.departmentRepository = departmentRepository;
        this.visaRequirementRepository = visaRequirementRepository;
        this.verificationRepository = verificationRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse stats() {
        return new AdminStatsResponse(
                universityRepository.count(),
                programRepository.count(),
                scholarshipRepository.count(),
                occupationRepository.count(),
                hospitalRepository.count(),
                departmentRepository.count(),
                visaRequirementRepository.count());
    }

    // ---------------------------------------------------------------- universities

    @Transactional(readOnly = true)
    public PageResponse<UniversityResponse> listUniversities(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "name");
        Page<University> result = hasText(q)
                ? universityRepository.findByNameContainingIgnoreCaseOrCountryContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : universityRepository.findAll(pageable);
        return PageResponse.from(result.map(UniversityResponse::from));
    }

    @Transactional(readOnly = true)
    public UniversityResponse getUniversity(UUID id) {
        return UniversityResponse.from(findUniversity(id));
    }

    @Transactional
    public UniversityResponse createUniversity(UniversityRequest request) {
        University university = new University(
                request.name(),
                request.country(),
                request.city(),
                request.website(),
                request.ranking(),
                request.description(),
                request.active());
        return UniversityResponse.from(universityRepository.save(university));
    }

    @Transactional
    public UniversityResponse updateUniversity(UUID id, UniversityRequest request) {
        University university = findUniversity(id);
        university.updateDetails(
                request.name(),
                request.country(),
                request.city(),
                request.website(),
                request.ranking(),
                request.description(),
                request.active());
        return UniversityResponse.from(university);
    }

    @Transactional
    public void deleteUniversity(UUID id) {
        universityRepository.delete(findUniversity(id));
        verificationRepository.deleteByTargetTypeAndTargetId(ReferenceDataType.UNIVERSITY, id);
    }

    // -------------------------------------------------------------------- programs

    @Transactional(readOnly = true)
    public PageResponse<ProgramResponse> listPrograms(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "name");
        Page<Program> result = hasText(q)
                ? programRepository.findByNameContainingIgnoreCaseOrFieldContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : programRepository.findAll(pageable);
        return PageResponse.from(result.map(ProgramResponse::from));
    }

    @Transactional(readOnly = true)
    public ProgramResponse getProgram(UUID id) {
        return ProgramResponse.from(findProgram(id));
    }

    @Transactional
    public ProgramResponse createProgram(ProgramRequest request) {
        University university = findUniversity(request.universityId());
        Program program = new Program(
                university,
                request.name(),
                request.degreeLevel(),
                request.field(),
                request.durationMonths(),
                request.tuitionPerYear(),
                request.currency(),
                request.minGpa(),
                request.minLanguageScore(),
                request.intake(),
                request.applicationDeadline());
        return ProgramResponse.from(programRepository.save(program));
    }

    @Transactional
    public ProgramResponse updateProgram(UUID id, ProgramRequest request) {
        Program program = findProgram(id);
        University university = findUniversity(request.universityId());
        program.moveTo(university);
        program.updateDetails(
                request.name(),
                request.degreeLevel(),
                request.field(),
                request.durationMonths(),
                request.tuitionPerYear(),
                request.currency(),
                request.minGpa(),
                request.minLanguageScore(),
                request.intake(),
                request.applicationDeadline());
        return ProgramResponse.from(program);
    }

    @Transactional
    public void deleteProgram(UUID id) {
        programRepository.delete(findProgram(id));
    }

    // ---------------------------------------------------------------- scholarships

    @Transactional(readOnly = true)
    public PageResponse<ScholarshipResponse> listScholarships(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "name");
        Page<Scholarship> result = hasText(q)
                ? scholarshipRepository.findByNameContainingIgnoreCaseOrProviderContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : scholarshipRepository.findAll(pageable);
        return PageResponse.from(result.map(ScholarshipResponse::from));
    }

    @Transactional(readOnly = true)
    public ScholarshipResponse getScholarship(UUID id) {
        return ScholarshipResponse.from(findScholarship(id));
    }

    @Transactional
    public ScholarshipResponse createScholarship(ScholarshipRequest request) {
        University university = loadOptionalUniversity(request.universityId());
        Scholarship scholarship = new Scholarship(
                request.name(),
                request.provider(),
                request.country(),
                university,
                request.fundingType(),
                request.amount(),
                request.currency(),
                request.degreeLevel(),
                request.eligibility(),
                request.deadline(),
                request.link());
        return ScholarshipResponse.from(scholarshipRepository.save(scholarship));
    }

    @Transactional
    public ScholarshipResponse updateScholarship(UUID id, ScholarshipRequest request) {
        Scholarship scholarship = findScholarship(id);
        University university = loadOptionalUniversity(request.universityId());
        scholarship.assignUniversity(university);
        scholarship.updateDetails(
                request.name(),
                request.provider(),
                request.country(),
                request.fundingType(),
                request.amount(),
                request.currency(),
                request.degreeLevel(),
                request.eligibility(),
                request.deadline(),
                request.link());
        return ScholarshipResponse.from(scholarship);
    }

    @Transactional
    public void deleteScholarship(UUID id) {
        scholarshipRepository.delete(findScholarship(id));
        verificationRepository.deleteByTargetTypeAndTargetId(ReferenceDataType.SCHOLARSHIP, id);
    }

    // ----------------------------------------------------------------- occupations

    @Transactional(readOnly = true)
    public PageResponse<OccupationResponse> listOccupations(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "title");
        Page<Occupation> result = hasText(q)
                ? occupationRepository.findByTitleContainingIgnoreCaseOrCountryContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : occupationRepository.findAll(pageable);
        return PageResponse.from(result.map(OccupationResponse::from));
    }

    @Transactional(readOnly = true)
    public OccupationResponse getOccupation(UUID id) {
        return OccupationResponse.from(findOccupation(id));
    }

    @Transactional
    public OccupationResponse createOccupation(OccupationRequest request) {
        validateSalary(request.averageSalary(), request.currency());
        Occupation occupation = new Occupation(
                request.title(),
                request.code(),
                request.description(),
                request.requiredSkills(),
                request.minQualification(),
                request.demandLevel(),
                request.averageSalary(),
                request.currency(),
                request.country());
        return OccupationResponse.from(occupationRepository.save(occupation));
    }

    @Transactional
    public OccupationResponse updateOccupation(UUID id, OccupationRequest request) {
        validateSalary(request.averageSalary(), request.currency());
        Occupation occupation = findOccupation(id);
        occupation.updateDetails(
                request.title(),
                request.code(),
                request.description(),
                request.requiredSkills(),
                request.minQualification(),
                request.demandLevel(),
                request.averageSalary(),
                request.currency(),
                request.country());
        return OccupationResponse.from(occupation);
    }

    @Transactional
    public void deleteOccupation(UUID id) {
        occupationRepository.delete(findOccupation(id));
        verificationRepository.deleteByTargetTypeAndTargetId(ReferenceDataType.OCCUPATION, id);
    }

    // ------------------------------------------------------------------- hospitals

    @Transactional(readOnly = true)
    public PageResponse<HospitalResponse> listHospitals(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "name");
        Page<Hospital> result = hasText(q)
                ? hospitalRepository.findByNameContainingIgnoreCaseOrCityContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : hospitalRepository.findAll(pageable);
        return PageResponse.from(result.map(HospitalResponse::from));
    }

    @Transactional(readOnly = true)
    public HospitalResponse getHospital(UUID id) {
        return HospitalResponse.from(findHospital(id));
    }

    @Transactional
    public HospitalResponse createHospital(HospitalRequest request) {
        Hospital hospital = new Hospital(
                request.name(),
                request.country(),
                request.city(),
                request.address(),
                request.website());
        return HospitalResponse.from(hospitalRepository.save(hospital));
    }

    @Transactional
    public HospitalResponse updateHospital(UUID id, HospitalRequest request) {
        Hospital hospital = findHospital(id);
        hospital.updateDetails(
                request.name(),
                request.country(),
                request.city(),
                request.address(),
                request.website());
        return HospitalResponse.from(hospital);
    }

    @Transactional
    public void deleteHospital(UUID id) {
        hospitalRepository.delete(findHospital(id));
        verificationRepository.deleteByTargetTypeAndTargetId(ReferenceDataType.HOSPITAL, id);
    }

    // ----------------------------------------------------------------- departments

    @Transactional(readOnly = true)
    public PageResponse<DepartmentResponse> listDepartments(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "name");
        Page<Department> result = hasText(q)
                ? departmentRepository.findByNameContainingIgnoreCase(q.trim(), pageable)
                : departmentRepository.findAll(pageable);
        return PageResponse.from(result.map(DepartmentResponse::from));
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartment(UUID id) {
        return DepartmentResponse.from(findDepartment(id));
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        Hospital hospital = findHospital(request.hospitalId());
        Department department = new Department(
                hospital,
                request.name(),
                request.description(),
                request.services());
        return DepartmentResponse.from(departmentRepository.save(department));
    }

    @Transactional
    public DepartmentResponse updateDepartment(UUID id, DepartmentRequest request) {
        Department department = findDepartment(id);
        Hospital hospital = findHospital(request.hospitalId());
        department.moveTo(hospital);
        department.updateDetails(request.name(), request.description(), request.services());
        return DepartmentResponse.from(department);
    }

    @Transactional
    public void deleteDepartment(UUID id) {
        departmentRepository.delete(findDepartment(id));
    }

    // ------------------------------------------------------------ visa requirements

    @Transactional(readOnly = true)
    public PageResponse<VisaRequirementResponse> listVisaRequirements(int page, int size, String q) {
        Pageable pageable = pageable(page, size, "country");
        Page<VisaRequirement> result = hasText(q)
                ? visaRequirementRepository.findByCountryContainingIgnoreCaseOrVisaTypeContainingIgnoreCase(
                        q.trim(), q.trim(), pageable)
                : visaRequirementRepository.findAll(pageable);
        return PageResponse.from(result.map(VisaRequirementResponse::from));
    }

    @Transactional(readOnly = true)
    public VisaRequirementResponse getVisaRequirement(UUID id) {
        return VisaRequirementResponse.from(findVisaRequirement(id));
    }

    @Transactional
    public VisaRequirementResponse createVisaRequirement(VisaRequirementRequest request) {
        validateFunds(request.minFundsPerYear(), request.currency());
        VisaRequirement visaRequirement = new VisaRequirement(
                request.country(),
                request.visaType(),
                request.minFundsPerYear(),
                request.currency(),
                request.requiredDocuments(),
                request.processingTimeDays(),
                request.interviewRequired(),
                request.notes());
        return VisaRequirementResponse.from(visaRequirementRepository.save(visaRequirement));
    }

    @Transactional
    public VisaRequirementResponse updateVisaRequirement(UUID id, VisaRequirementRequest request) {
        validateFunds(request.minFundsPerYear(), request.currency());
        VisaRequirement visaRequirement = findVisaRequirement(id);
        visaRequirement.updateDetails(
                request.country(),
                request.visaType(),
                request.minFundsPerYear(),
                request.currency(),
                request.requiredDocuments(),
                request.processingTimeDays(),
                request.interviewRequired(),
                request.notes());
        return VisaRequirementResponse.from(visaRequirement);
    }

    @Transactional
    public void deleteVisaRequirement(UUID id) {
        visaRequirementRepository.delete(findVisaRequirement(id));
        verificationRepository.deleteByTargetTypeAndTargetId(ReferenceDataType.VISA_REQUIREMENT, id);
    }

    // -------------------------------------------------------------------- helpers

    private static void validateSalary(BigDecimal averageSalary, String currency) {
        if ((averageSalary == null) != (currency == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Average salary and currency must be provided together");
        }
    }

    private static void validateFunds(BigDecimal minFundsPerYear, String currency) {
        if ((minFundsPerYear == null) != (currency == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Minimum funds and currency must be provided together");
        }
    }

    private University findUniversity(UUID id) {
        return universityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("University not found"));
    }

    private University loadOptionalUniversity(UUID id) {
        return id == null ? null : findUniversity(id);
    }

    private Program findProgram(UUID id) {
        return programRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Program not found"));
    }

    private Scholarship findScholarship(UUID id) {
        return scholarshipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scholarship not found"));
    }

    private Occupation findOccupation(UUID id) {
        return occupationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Occupation not found"));
    }

    private Hospital findHospital(UUID id) {
        return hospitalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
    }

    private Department findDepartment(UUID id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }

    private VisaRequirement findVisaRequirement(UUID id) {
        return visaRequirementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visa requirement not found"));
    }

    private static Pageable pageable(int page, int size, String sortProperty) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, sortProperty));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
