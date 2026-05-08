package com.plasmit.hospital.core.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.plasmit.hospital.core.exception.ApiException;
import com.plasmit.hospital.core.repository.HospitalCoreRepository;
import com.plasmit.hospital.core.repository.HospitalCoreRepository.BranchOption;
import com.plasmit.hospital.core.repository.HospitalCoreRepository.DepartmentOption;
import com.plasmit.hospital.core.repository.HospitalCoreRepository.HospitalProfile;
import com.plasmit.hospital.core.repository.HospitalCoreRepository.ReferenceOption;
import com.plasmit.hospital.core.repository.HospitalCoreRepository.SettingRecord;
import com.plasmit.hospital.core.security.SecurityConfig.CurrentUser;
import com.plasmit.hospital.core.security.SecurityConfig.TenantContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

@Service
public class HospitalCoreService {

    private static final Logger log = LoggerFactory.getLogger(HospitalCoreService.class);

    private final HospitalCoreRepository repository;

    public HospitalCoreService(HospitalCoreRepository repository) {
        this.repository = repository;
    }

    public SettingsResponse getSettings() {

        CurrentUser currentUser = requireUser();
        requirePermission(currentUser, "settings.view");

        log.info("Fetching hospital settings. userId={} tenantId={} hospitalId={}",
                currentUser.getUserId(),
                currentUser.getTenantId(),
                currentUser.getHospitalId());

        HospitalProfile hospital = repository.findHospitalProfile(
                currentUser.getTenantId(),
                currentUser.getHospitalId()
        ).orElseThrow(() -> ApiException.notFound("Hospital profile not found."));

        List<BranchOption> branches = repository.findBranches(
                currentUser.getTenantId(),
                currentUser.getHospitalId()
        );

        List<DepartmentOption> departments = repository.findDepartments(
                currentUser.getTenantId(),
                currentUser.getHospitalId(),
                currentUser.getBranchId()
        );

        List<SettingRecord> settingRecords = repository.findSettings(
                currentUser.getTenantId(),
                currentUser.getHospitalId()
        );

        Map<String, String> settings = settingRecords.stream()
                .collect(Collectors.toMap(
                        SettingRecord::key,
                        SettingRecord::value,
                        (first, second) -> second
                ));

        return new SettingsResponse(
                hospital,
                branches,
                departments,
                settings
        );
    }

    public List<BranchOption> getBranches() {

        CurrentUser currentUser = requireUser();
        requirePermission(currentUser, "settings.view");

        log.info("Fetching branch reference. tenantId={} hospitalId={}",
                currentUser.getTenantId(), currentUser.getHospitalId());

        return repository.findBranches(currentUser.getTenantId(), currentUser.getHospitalId());
    }

    public List<DepartmentOption> getDepartments() {

        CurrentUser currentUser = requireUser();
        requirePermission(currentUser, "settings.view");

        log.info("Fetching department reference. tenantId={} hospitalId={} branchId={}",
                currentUser.getTenantId(),
                currentUser.getHospitalId(),
                currentUser.getBranchId());

        return repository.findDepartments(
                currentUser.getTenantId(),
                currentUser.getHospitalId(),
                currentUser.getBranchId()
        );
    }

    public List<ReferenceOption> getBloodGroups() {
        return getReference("BLOOD_GROUP", "patients.view");
    }

    public List<ReferenceOption> getPaymentMethods() {
        return getReference("PAYMENT_METHOD", "billing.view");
    }

    public List<ReferenceOption> getAppointmentTypes() {
        return getReference("APPOINTMENT_TYPE", "appointments.view");
    }

    public List<ReferenceOption> getSourceChannels() {
        return getReference("SOURCE_CHANNEL", "billing.view");
    }

    public List<ReferenceOption> getPayerTypes() {
        return getReference("PAYER_TYPE", "patients.view");
    }

    private List<ReferenceOption> getReference(String referenceType, String permission) {

        CurrentUser currentUser = requireUser();
        requirePermission(currentUser, permission);

        log.info("Fetching reference. referenceType={} tenantId={} hospitalId={}",
                referenceType,
                currentUser.getTenantId(),
                currentUser.getHospitalId());

        return repository.findReferenceValues(
                currentUser.getTenantId(),
                currentUser.getHospitalId(),
                referenceType
        );
    }

    private CurrentUser requireUser() {

        CurrentUser currentUser = TenantContext.get();

        if (currentUser == null) {
            throw ApiException.unauthorized("Authentication required.");
        }

        return currentUser;
    }

    private void requirePermission(CurrentUser currentUser, String permission) {

        if (!currentUser.hasPermission(permission)) {
            log.warn("Permission denied. userId={} permission={}",
                    currentUser.getUserId(), permission);

            throw ApiException.forbidden("Permission denied.");
        }
    }

    public record SettingsResponse(
            HospitalProfile hospital,
            List<BranchOption> branches,
            List<DepartmentOption> departments,
            Map<String, String> settings
    ) {
    }
}