package hu.daniinc.reservation.service.impl;

import hu.daniinc.reservation.domain.BusinessEmployee;
import hu.daniinc.reservation.domain.CustomWorkingHours;
import hu.daniinc.reservation.domain.enumeration.BusinessPermission;
import hu.daniinc.reservation.repository.BusinessEmployeeRepository;
import hu.daniinc.reservation.repository.CustomWorkingHoursRepository;
import hu.daniinc.reservation.service.CustomWorkingHoursService;
import hu.daniinc.reservation.service.dto.CustomWorkingHoursDTO;
import hu.daniinc.reservation.service.mapper.CustomWorkingHoursMapper;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link hu.daniinc.reservation.domain.CustomWorkingHours}.
 */
@Service
@Transactional
public class CustomWorkingHoursServiceImpl implements CustomWorkingHoursService {

    private static final Logger LOG = LoggerFactory.getLogger(CustomWorkingHoursServiceImpl.class);

    private final CustomWorkingHoursRepository customWorkingHoursRepository;

    private final CustomWorkingHoursMapper customWorkingHoursMapper;
    private final BusinessEmployeeRepository businessEmployeeRepository;

    public CustomWorkingHoursServiceImpl(
        CustomWorkingHoursRepository customWorkingHoursRepository,
        CustomWorkingHoursMapper customWorkingHoursMapper,
        BusinessEmployeeRepository businessEmployeeRepository
    ) {
        this.customWorkingHoursRepository = customWorkingHoursRepository;
        this.customWorkingHoursMapper = customWorkingHoursMapper;
        this.businessEmployeeRepository = businessEmployeeRepository;
    }

    @Override
    public CustomWorkingHoursDTO save(CustomWorkingHoursDTO customWorkingHoursDTO, Long businessId) {
        LOG.debug("Request to save CustomWorkingHours : {}", customWorkingHoursDTO);
        CustomWorkingHours customWorkingHours = customWorkingHoursMapper.toEntity(customWorkingHoursDTO);
        Long employeeId = customWorkingHoursDTO.getBusinessEmployee() == null ? null : customWorkingHoursDTO.getBusinessEmployee().getId();
        BusinessEmployee target = employeeId == null
            ? businessEmployeeRepository.findByUserLoginAndBusinessId(businessId).orElseThrow()
            : businessEmployeeRepository.findByBusinessIdAndBusinessEmployeeId(businessId, employeeId).orElseThrow();
        assertCanEdit(target, businessId);
        customWorkingHours.setBusinessEmployee(target);
        customWorkingHours = customWorkingHoursRepository.save(customWorkingHours);
        return customWorkingHoursMapper.toDto(customWorkingHours);
    }

    @Override
    public CustomWorkingHoursDTO update(CustomWorkingHoursDTO customWorkingHoursDTO, Long businessId) {
        LOG.debug("Request to update CustomWorkingHours : {}", customWorkingHoursDTO);
        CustomWorkingHours customWorkingHours = customWorkingHoursRepository
            .findByIdAndBusinessId(customWorkingHoursDTO.getId(), businessId)
            .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Custom working hours not found"));
        assertCanEdit(customWorkingHours.getBusinessEmployee(), businessId);
        customWorkingHours.setWorkDate(customWorkingHoursDTO.getWorkDate());
        customWorkingHours.setStartTime(customWorkingHoursDTO.getStartTime());
        customWorkingHours.setEndTime(customWorkingHoursDTO.getEndTime());
        customWorkingHours = customWorkingHoursRepository.save(customWorkingHours);
        return customWorkingHoursMapper.toDto(customWorkingHours);
    }

    @Override
    public Optional<CustomWorkingHoursDTO> partialUpdate(CustomWorkingHoursDTO customWorkingHoursDTO, Long businessId) {
        LOG.debug("Request to partially update CustomWorkingHours : {}", customWorkingHoursDTO);

        return customWorkingHoursRepository
            .findByIdAndBusinessId(customWorkingHoursDTO.getId(), businessId)
            .map(existingCustomWorkingHours -> {
                assertCanEdit(existingCustomWorkingHours.getBusinessEmployee(), businessId);
                BusinessEmployee originalEmployee = existingCustomWorkingHours.getBusinessEmployee();
                customWorkingHoursMapper.partialUpdate(existingCustomWorkingHours, customWorkingHoursDTO);
                existingCustomWorkingHours.setBusinessEmployee(originalEmployee);

                return existingCustomWorkingHours;
            })
            .map(customWorkingHoursRepository::save)
            .map(customWorkingHoursMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomWorkingHoursDTO> findAll(Long businessId, Pageable pageable) {
        LOG.debug("Request to get all CustomWorkingHours");
        return customWorkingHoursRepository.findAllByBusinessId(businessId, pageable).map(customWorkingHoursMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CustomWorkingHoursDTO> findOne(Long id, Long businessId) {
        LOG.debug("Request to get CustomWorkingHours : {}", id);
        return customWorkingHoursRepository.findByIdAndBusinessId(id, businessId).map(customWorkingHoursMapper::toDto);
    }

    @Override
    public void delete(Long id, Long businessId) {
        LOG.debug("Request to delete CustomWorkingHours : {}", id);
        CustomWorkingHours hours = customWorkingHoursRepository
            .findByIdAndBusinessId(id, businessId)
            .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Custom working hours not found"));
        assertCanEdit(hours.getBusinessEmployee(), businessId);
        customWorkingHoursRepository.delete(hours);
    }

    private void assertCanEdit(BusinessEmployee target, Long businessId) {
        BusinessEmployee requester = businessEmployeeRepository
            .findByUserLoginAndBusinessId(businessId)
            .orElseThrow(() -> new AccessDeniedException("Employee not found"));
        if (!Objects.equals(requester.getId(), target.getId()) && !requester.hasPermission(BusinessPermission.EDIT_ALL_SCHEDULES)) {
            throw new AccessDeniedException("You cannot modify another employee's schedule");
        }
    }
}
