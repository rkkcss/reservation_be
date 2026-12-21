package hu.daniinc.reservation.service.impl;

import hu.daniinc.reservation.domain.BusinessEmployee;
import hu.daniinc.reservation.domain.WorkingHours;
import hu.daniinc.reservation.domain.enumeration.BusinessPermission;
import hu.daniinc.reservation.repository.BusinessEmployeeRepository;
import hu.daniinc.reservation.repository.BusinessRepository;
import hu.daniinc.reservation.repository.WorkingHoursRepository;
import hu.daniinc.reservation.service.WorkingHoursService;
import hu.daniinc.reservation.service.dto.WorkingHoursDTO;
import hu.daniinc.reservation.service.mapper.WorkingHoursMapper;
import hu.daniinc.reservation.web.rest.errors.GeneralException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Service Implementation for managing {@link hu.daniinc.reservation.domain.WorkingHours}.
 */
@Service
@Transactional
public class WorkingHoursServiceImpl implements WorkingHoursService {

    private static final Logger LOG = LoggerFactory.getLogger(WorkingHoursServiceImpl.class);

    private final WorkingHoursRepository workingHoursRepository;

    private final WorkingHoursMapper workingHoursMapper;
    private final BusinessRepository businessRepository;
    private final BusinessEmployeeRepository businessEmployeeRepository;

    public WorkingHoursServiceImpl(
        WorkingHoursRepository workingHoursRepository,
        WorkingHoursMapper workingHoursMapper,
        BusinessRepository businessRepository,
        BusinessEmployeeRepository businessEmployeeRepository
    ) {
        this.workingHoursRepository = workingHoursRepository;
        this.workingHoursMapper = workingHoursMapper;
        this.businessRepository = businessRepository;
        this.businessEmployeeRepository = businessEmployeeRepository;
    }

    @Override
    public WorkingHoursDTO save(WorkingHoursDTO workingHoursDTO, Long businessId) {
        LOG.debug("Request to save WorkingHours : {}", workingHoursDTO);
        WorkingHours workingHours = workingHoursMapper.toEntity(workingHoursDTO);
        workingHours.setBusinessEmployee(
            businessEmployeeRepository
                .findByUserLoginAndBusinessId(businessId)
                .orElseThrow(() -> new GeneralException("Employee not found!", "employee-not-found", HttpStatus.NOT_FOUND))
        );
        workingHours = workingHoursRepository.save(workingHours);
        return workingHoursMapper.toDto(workingHours);
    }

    @Override
    public WorkingHoursDTO update(WorkingHoursDTO workingHoursDTO, Long businessId) {
        LOG.debug("Request to update WorkingHours : {}", workingHoursDTO);
        WorkingHours workingHours = workingHoursRepository
            .findByIdAndBusinessId(workingHoursDTO.getId(), businessId)
            .orElseThrow(() -> new GeneralException("Working hours not found!", "working-hours-not-found", HttpStatus.NOT_FOUND));
        assertCanEdit(workingHours.getBusinessEmployee(), businessId);
        workingHours.setDayOfWeek(workingHoursDTO.getDayOfWeek());
        workingHours.setStartTime(workingHoursDTO.getStartTime());
        workingHours.setEndTime(workingHoursDTO.getEndTime());
        workingHours = workingHoursRepository.save(workingHours);
        return workingHoursMapper.toDto(workingHours);
    }

    @Override
    public Optional<WorkingHoursDTO> partialUpdate(WorkingHoursDTO workingHoursDTO, Long businessId) {
        LOG.debug("Request to partially update WorkingHours : {}", workingHoursDTO);

        return workingHoursRepository
            .findByIdAndBusinessId(workingHoursDTO.getId(), businessId)
            .map(existingWorkingHours -> {
                assertCanEdit(existingWorkingHours.getBusinessEmployee(), businessId);
                workingHoursMapper.partialUpdate(existingWorkingHours, workingHoursDTO);

                return existingWorkingHours;
            })
            .map(workingHoursRepository::save)
            .map(workingHoursMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WorkingHoursDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all WorkingHours");
        return workingHoursRepository.findAll(pageable).map(workingHoursMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<WorkingHoursDTO> findOne(Long id, Long businessId) {
        LOG.debug("Request to get WorkingHours : {}", id);
        return workingHoursRepository.findByIdAndBusinessId(id, businessId).map(workingHoursMapper::toDto);
    }

    @Override
    public void delete(Long id, Long businessId) {
        LOG.debug("Request to delete WorkingHours : {}", id);
        WorkingHours hours = workingHoursRepository
            .findByIdAndBusinessId(id, businessId)
            .orElseThrow(() -> new GeneralException("Working hours not found!", "working-hours-not-found", HttpStatus.NOT_FOUND));
        assertCanEdit(hours.getBusinessEmployee(), businessId);
        workingHoursRepository.delete(hours);
    }

    @Override
    public List<WorkingHoursDTO> getAllByBusinessAndEmployeeId(Long businessId, Long employeeId) {
        return workingHoursRepository
            .findAllByBusinessAndEmployeeId(businessId, employeeId)
            .stream()
            .map(workingHoursMapper::toDto)
            .collect(Collectors.toList());
    }

    @Override
    public Void updateWorkingHours(Long businessId, Long employeeId, List<WorkingHoursDTO> newHours) {
        // Get existing working hours
        Set<WorkingHours> existingHours = workingHoursRepository.findAllByBusinessAndEmployeeId(businessId, employeeId);

        // Extract IDs from new DTOs
        Set<Long> newHourIds = newHours.stream().map(WorkingHoursDTO::getId).filter(Objects::nonNull).collect(Collectors.toSet());

        // Delete hours not present in the new list
        existingHours.stream().filter(hour -> !newHourIds.contains(hour.getId())).forEach(workingHoursRepository::delete);

        BusinessEmployee employee = businessEmployeeRepository
            .findByBusinessIdAndBusinessEmployeeId(businessId, employeeId)
            .orElseThrow(() -> new GeneralException("Employee not found!", "employee-not-found", HttpStatus.NOT_FOUND));
        assertCanEdit(employee, businessId);

        // Process each DTO
        for (WorkingHoursDTO dto : newHours) {
            if (dto.getId() != null) {
                // Update existing entry
                WorkingHours existing = existingHours
                    .stream()
                    .filter(h -> h.getId().equals(dto.getId()))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid working hour ID"));

                existing.setDayOfWeek(dto.getDayOfWeek());
                existing.setStartTime(dto.getStartTime());
                existing.setEndTime(dto.getEndTime());
                workingHoursRepository.save(existing);
            } else {
                // Create new entry
                WorkingHours newHour = new WorkingHours();
                newHour.setBusinessEmployee(employee);
                newHour.setDayOfWeek(dto.getDayOfWeek());
                newHour.setStartTime(dto.getStartTime());
                newHour.setEndTime(dto.getEndTime());
                workingHoursRepository.save(newHour);
            }
        }

        return null;
    }

    private void assertCanEdit(BusinessEmployee target, Long businessId) {
        BusinessEmployee requester = businessEmployeeRepository
            .findByUserLoginAndBusinessId(businessId)
            .orElseThrow(() -> new GeneralException("Employee not found!", "employee-not-found", HttpStatus.FORBIDDEN));
        if (!Objects.equals(requester.getId(), target.getId()) && !requester.hasPermission(BusinessPermission.EDIT_ALL_SCHEDULES)) {
            throw new org.springframework.security.access.AccessDeniedException("You cannot modify another employee's schedule");
        }
    }

    //return all the working hours by businessId -> logged in user
    @Override
    public List<WorkingHoursDTO> getAllOwnWorkingHours(Long businessId) {
        return workingHoursRepository
            .findByBusinessUserLogin(businessId)
            .stream()
            .map(workingHoursMapper::toDto)
            .collect(Collectors.toList());
    }
}
