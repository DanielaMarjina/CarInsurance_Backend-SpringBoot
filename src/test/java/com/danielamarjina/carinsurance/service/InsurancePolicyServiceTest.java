package com.danielamarjina.carinsurance.service;

import com.danielamarjina.carinsurance.dto.request.InsurancePolicyRequest;
import com.danielamarjina.carinsurance.dto.response.InsurancePolicyIsValidResponse;
import com.danielamarjina.carinsurance.dto.response.InsurancePolicyResponse;
import com.danielamarjina.carinsurance.entity.Car;
import com.danielamarjina.carinsurance.entity.InsurancePolicy;
import com.danielamarjina.carinsurance.enums.InsurancePackage;
import com.danielamarjina.carinsurance.enums.InsurancePolicyStatus;
import com.danielamarjina.carinsurance.exception.ActivePolicyNotFoundException;
import com.danielamarjina.carinsurance.exception.CarNotFoundException;
import com.danielamarjina.carinsurance.exception.InsurancePolicyNotFoundException;
import com.danielamarjina.carinsurance.exception.OverlappingInsurancePolicyException;
import com.danielamarjina.carinsurance.mapper.InsurancePolicyMapper;
import com.danielamarjina.carinsurance.repository.CarRepository;
import com.danielamarjina.carinsurance.repository.InsurancePolicyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsurancePolicyServiceTest {
    @Mock
    private InsurancePolicyRepository insurancePolicyRepository;

    @Mock
    private InsurancePolicyMapper insurancePolicyMapper;

    @Mock
    private CarRepository carRepository;

    @InjectMocks
    private InsurancePolicyService insurancePolicyService;

    @Test
    void createPolicy_shouldCreatePolicy_whenCarExistsAndEndDateIsInTheFuture(){
        UUID carId= UUID.randomUUID();
        InsurancePolicyRequest insurancePolicyRequest=new InsurancePolicyRequest();
        insurancePolicyRequest.setStartDate(LocalDate.now());
        insurancePolicyRequest.setEndDate(LocalDate.now().plusDays(30));
        Car car=new Car();
        InsurancePolicy insurancePolicy=new InsurancePolicy();
        InsurancePolicyResponse insurancePolicyResponse=new InsurancePolicyResponse();
        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));
        when(insurancePolicyMapper.toEntity(insurancePolicyRequest))
                .thenReturn(insurancePolicy);
        insurancePolicy.setCar(car);
        when(insurancePolicyRepository.save(insurancePolicy))
                .thenReturn(insurancePolicy);
        when(insurancePolicyMapper.toResponse(insurancePolicy))
                .thenReturn(insurancePolicyResponse);

        InsurancePolicyResponse result=insurancePolicyService.createPolicy(carId,insurancePolicyRequest);

        assertEquals(insurancePolicyResponse,result);
        assertEquals(InsurancePolicyStatus.ACTIVE,insurancePolicy.getStatus());

        verify(carRepository).findById(carId);
        verify(insurancePolicyMapper).toEntity(insurancePolicyRequest);
        verify(insurancePolicyRepository).save(insurancePolicy);
        verify(insurancePolicyMapper).toResponse(insurancePolicy);
    }

    @Test
    void createPolicy_shouldCreatePolicy_whenCarExistsAndEndDateIsInThePast(){
        UUID carId= UUID.randomUUID();
        InsurancePolicyRequest insurancePolicyRequest=new InsurancePolicyRequest();
        insurancePolicyRequest.setEndDate(LocalDate.now().minusDays(1));
        Car car=new Car();
        InsurancePolicy insurancePolicy=new InsurancePolicy();
        InsurancePolicyResponse insurancePolicyResponse=new InsurancePolicyResponse();
        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));
        when(insurancePolicyMapper.toEntity(insurancePolicyRequest))
                .thenReturn(insurancePolicy);
        insurancePolicy.setCar(car);
        when(insurancePolicyRepository.save(insurancePolicy))
                .thenReturn(insurancePolicy);
        when(insurancePolicyMapper.toResponse(insurancePolicy))
                .thenReturn(insurancePolicyResponse);

        InsurancePolicyResponse result=insurancePolicyService.createPolicy(carId,insurancePolicyRequest);

        assertEquals(insurancePolicyResponse,result);
        assertEquals(InsurancePolicyStatus.EXPIRED,insurancePolicy.getStatus());

        verify(carRepository).findById(carId);
        verify(insurancePolicyMapper).toEntity(insurancePolicyRequest);
        verify(insurancePolicyRepository).save(insurancePolicy);
        verify(insurancePolicyMapper).toResponse(insurancePolicy);
    }

    @Test
    void createPolicy_shouldThrowException_whenCarDoesNotExist(){
        UUID carId= UUID.randomUUID();
        InsurancePolicyRequest insurancePolicyRequest=new InsurancePolicyRequest();
        when(carRepository.findById(carId))
                .thenReturn(Optional.empty());
        assertThrows(CarNotFoundException.class,
                ()->insurancePolicyService.createPolicy(carId,insurancePolicyRequest));
        verify(carRepository).findById(carId);
    }

    @Test
    void createPolicy_shouldThrowException_whenOverlappingPolicies(){
        UUID carId=UUID.randomUUID();
        Car car=new Car();
        InsurancePolicyRequest request=new InsurancePolicyRequest();
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(30));
        when(carRepository.findById(carId)).thenReturn(Optional.of(car));
        when(insurancePolicyRepository.existsByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                car,request.getEndDate(),request.getStartDate()
        )).thenReturn(true);
        assertThrows(OverlappingInsurancePolicyException.class,
                ()->insurancePolicyService.createPolicy(carId,request));
    }

    @Test
    void getAllPolicies_shouldReturnAllPolicies_whenNoFiltersAreProvided(){
        InsurancePolicy insurancePolicy1=new InsurancePolicy();
        InsurancePolicy insurancePolicy2=new InsurancePolicy();
        List<InsurancePolicy> policies= List.of(
                insurancePolicy1,
                insurancePolicy2
        );
        InsurancePolicyResponse insurancePolicyResponse1=new InsurancePolicyResponse();
        InsurancePolicyResponse insurancePolicyResponse2=new InsurancePolicyResponse();
        Pageable pageable= PageRequest.of(0,10);
        Page<InsurancePolicy> polciesPage=new PageImpl<>(policies,pageable,policies.size());

        when(insurancePolicyRepository.findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable)))
                .thenReturn(polciesPage);
        when(insurancePolicyMapper.toResponse(insurancePolicy1))
                .thenReturn(insurancePolicyResponse1);
        when(insurancePolicyMapper.toResponse(insurancePolicy2))
                .thenReturn(insurancePolicyResponse2);

        Page<InsurancePolicyResponse> result=insurancePolicyService.getAllPolicies(null,null,pageable);
        assertEquals(List.of(insurancePolicyResponse1,insurancePolicyResponse2),result.getContent());
        assertEquals(2,result.getTotalElements());
        verify(insurancePolicyRepository).findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable));
        verify(insurancePolicyMapper).toResponse(insurancePolicy1);
        verify(insurancePolicyMapper).toResponse(insurancePolicy2);
    }

    @Test
    void getAllPolicies_shouldReturnFilteredPolicies_whenProviderIsProvided(){
        InsurancePackage insurancePackage=InsurancePackage.BASIC;
        InsurancePolicy insurancePolicy1=new InsurancePolicy();
        InsurancePolicy insurancePolicy2=new InsurancePolicy();
        List<InsurancePolicy> policies= List.of(
                insurancePolicy1,
                insurancePolicy2
        );
        InsurancePolicyResponse insurancePolicyResponse1=new InsurancePolicyResponse();
        InsurancePolicyResponse insurancePolicyResponse2=new InsurancePolicyResponse();
        Pageable pageable= PageRequest.of(0,10);
        Page<InsurancePolicy> polciesPage=new PageImpl<>(policies,pageable,policies.size());

        when(insurancePolicyRepository.findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable)))
                .thenReturn(polciesPage);
        when(insurancePolicyMapper.toResponse(insurancePolicy1))
                .thenReturn(insurancePolicyResponse1);
        when(insurancePolicyMapper.toResponse(insurancePolicy2))
                .thenReturn(insurancePolicyResponse2);

        Page<InsurancePolicyResponse> result=insurancePolicyService.getAllPolicies(insurancePackage,null,pageable);
        assertEquals(List.of(insurancePolicyResponse1,insurancePolicyResponse2),result.getContent());
        assertEquals(2,result.getTotalElements());
        verify(insurancePolicyRepository).findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable));
        verify(insurancePolicyMapper).toResponse(insurancePolicy1);
        verify(insurancePolicyMapper).toResponse(insurancePolicy2);
    }

    @Test
    void getAllPolicies_shouldReturnFilteredPolicies_whenStatusIsProvided(){
        InsurancePolicyStatus insurancePolicyStatus=InsurancePolicyStatus.ACTIVE;
        InsurancePolicy insurancePolicy1=new InsurancePolicy();
        InsurancePolicy insurancePolicy2=new InsurancePolicy();
        List<InsurancePolicy> policies= List.of(
                insurancePolicy1,
                insurancePolicy2
        );
        InsurancePolicyResponse insurancePolicyResponse1=new InsurancePolicyResponse();
        InsurancePolicyResponse insurancePolicyResponse2=new InsurancePolicyResponse();
        Pageable pageable= PageRequest.of(0,10);
        Page<InsurancePolicy> polciesPage=new PageImpl<>(policies,pageable,policies.size());

        when(insurancePolicyRepository.findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable)))
                .thenReturn(polciesPage);
        when(insurancePolicyMapper.toResponse(insurancePolicy1))
                .thenReturn(insurancePolicyResponse1);
        when(insurancePolicyMapper.toResponse(insurancePolicy2))
                .thenReturn(insurancePolicyResponse2);

        Page<InsurancePolicyResponse> result=insurancePolicyService.getAllPolicies(null,insurancePolicyStatus,pageable);
        assertEquals(List.of(insurancePolicyResponse1,insurancePolicyResponse2),result.getContent());
        assertEquals(2,result.getTotalElements());
        verify(insurancePolicyRepository).findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable));
        verify(insurancePolicyMapper).toResponse(insurancePolicy1);
        verify(insurancePolicyMapper).toResponse(insurancePolicy2);
    }

    @Test
    void getAllPolicies_shouldReturnFilteredPolicies_whenAllFiltersAreProvided(){
        InsurancePackage insurancePackage=InsurancePackage.BASIC;
        InsurancePolicyStatus insurancePolicyStatus=InsurancePolicyStatus.ACTIVE;
        InsurancePolicy insurancePolicy1=new InsurancePolicy();
        InsurancePolicy insurancePolicy2=new InsurancePolicy();
        List<InsurancePolicy> policies= List.of(
                insurancePolicy1,
                insurancePolicy2
        );
        InsurancePolicyResponse insurancePolicyResponse1=new InsurancePolicyResponse();
        InsurancePolicyResponse insurancePolicyResponse2=new InsurancePolicyResponse();
        Pageable pageable= PageRequest.of(0,10);
        Page<InsurancePolicy> polciesPage=new PageImpl<>(policies,pageable,policies.size());

        when(insurancePolicyRepository.findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable)))
                .thenReturn(polciesPage);
        when(insurancePolicyMapper.toResponse(insurancePolicy1))
                .thenReturn(insurancePolicyResponse1);
        when(insurancePolicyMapper.toResponse(insurancePolicy2))
                .thenReturn(insurancePolicyResponse2);

        Page<InsurancePolicyResponse> result=insurancePolicyService.getAllPolicies(insurancePackage,insurancePolicyStatus,pageable);
        assertEquals(List.of(insurancePolicyResponse1,insurancePolicyResponse2),result.getContent());
        assertEquals(2,result.getTotalElements());
        verify(insurancePolicyRepository).findAll(ArgumentMatchers.<Specification<InsurancePolicy>>any(),
                eq(pageable));
        verify(insurancePolicyMapper).toResponse(insurancePolicy1);
        verify(insurancePolicyMapper).toResponse(insurancePolicy2);
    }

    @Test
    void getValidityPolicy_shouldReturnValidTrue_whenDateIsWithinPolicyPeriodAndCarAndPolicyExist() {
        UUID carId = UUID.randomUUID();

        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        LocalDate date = LocalDate.of(2026, 6, 15);

        Car car = new Car();
        InsurancePolicy policy = new InsurancePolicy();

        policy.setStartDate(startDate);
        policy.setEndDate(endDate);

        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));

        when(insurancePolicyRepository
                .findByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(car,date,date))
                .thenReturn(Optional.of(policy));

        InsurancePolicyIsValidResponse result =
                insurancePolicyService.getValidityPolicy(carId, date);

        assertEquals(carId, result.getCarId());
        assertEquals(date, result.getDate());
        assertTrue(result.getValid());

        verify(carRepository).findById(carId);
        verify(insurancePolicyRepository).findByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(car,date,date);
    }

    @Test
    void getValidityPolicy_shouldReturnValidFalse_whenDateIsOutsidePolicyPeriodAndCarAndPolicyExist() {
        UUID carId = UUID.randomUUID();

        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        LocalDate date = LocalDate.of(2025, 12, 15);

        Car car = new Car();
        InsurancePolicy policy = new InsurancePolicy();

        policy.setStartDate(startDate);
        policy.setEndDate(endDate);

        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));

        when(insurancePolicyRepository
                .findByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(car,date,date))
                .thenReturn(Optional.of(policy));

        InsurancePolicyIsValidResponse result =
                insurancePolicyService.getValidityPolicy(carId, date);

        assertEquals(carId, result.getCarId());
        assertEquals(date, result.getDate());
        assertFalse(result.getValid());

        verify(carRepository).findById(carId);
        verify(insurancePolicyRepository).findByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(car,date,date);
    }

    @Test
    void getValidityPolicy_shouldThrowException_whenCarDoesNotExist() {
        UUID carId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 6, 15);

        when(carRepository.findById(carId))
                .thenReturn(Optional.empty());

        assertThrows(
                CarNotFoundException.class,
                () -> insurancePolicyService.getValidityPolicy(carId, date)
        );

        verify(carRepository).findById(carId);
    }

    @Test
    void getValidityPolicy_shouldThrowException_whenPolicyDoesNotExist() {
        UUID carId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 6, 15);

        Car car = new Car();

        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));

        when(insurancePolicyRepository
                .findByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(car,date,date))
                .thenReturn(Optional.empty());

        assertThrows(
                InsurancePolicyNotFoundException.class,
                () -> insurancePolicyService.getValidityPolicy(carId, date)
        );

        verify(carRepository).findById(carId);
        verify(insurancePolicyRepository).findByCarAndStartDateLessThanEqualAndEndDateGreaterThanEqual(car,date,date);
    }

    @Test
    void getActivePolicy_shouldReturnActivePolicy_whenActivePolicyExists() {
        UUID carId = UUID.randomUUID();

        Car car = new Car();
        InsurancePolicy activePolicy = new InsurancePolicy();
        InsurancePolicyResponse policyResponse = new InsurancePolicyResponse();

        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));

        when(insurancePolicyRepository.findByCarAndStatus(
                car,
                InsurancePolicyStatus.ACTIVE))
                .thenReturn(Optional.of(activePolicy));

        when(insurancePolicyMapper.toResponse(activePolicy))
                .thenReturn(policyResponse);

        InsurancePolicyResponse result =
                insurancePolicyService.getActivePolicy(carId);

        assertEquals(policyResponse, result);

        verify(carRepository).findById(carId);
        verify(insurancePolicyRepository)
                .findByCarAndStatus(car, InsurancePolicyStatus.ACTIVE);
        verify(insurancePolicyMapper).toResponse(activePolicy);
    }

    @Test
    void getActivePolicy_shouldThrowException_whenCarDoesNotExist() {
        UUID carId = UUID.randomUUID();

        when(carRepository.findById(carId))
                .thenReturn(Optional.empty());

        assertThrows(
                CarNotFoundException.class,
                () -> insurancePolicyService.getActivePolicy(carId)
        );

        verify(carRepository).findById(carId);
    }

    @Test
    void getActivePolicy_shouldThrowException_whenActivePolicyDoesNotExist() {
        UUID carId = UUID.randomUUID();

        Car car = new Car();

        when(carRepository.findById(carId))
                .thenReturn(Optional.of(car));

        when(insurancePolicyRepository.findByCarAndStatus(
                car,
                InsurancePolicyStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThrows(
                ActivePolicyNotFoundException.class,
                () -> insurancePolicyService.getActivePolicy(carId)
        );

        verify(carRepository).findById(carId);
        verify(insurancePolicyRepository)
                .findByCarAndStatus(car, InsurancePolicyStatus.ACTIVE);
    }
}