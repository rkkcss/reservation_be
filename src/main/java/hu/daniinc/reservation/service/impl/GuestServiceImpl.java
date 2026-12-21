package hu.daniinc.reservation.service.impl;

import hu.daniinc.reservation.domain.Appointment;
import hu.daniinc.reservation.domain.BusinessEmployee;
import hu.daniinc.reservation.domain.Guest;
import hu.daniinc.reservation.domain.enumeration.AppointmentStatus;
import hu.daniinc.reservation.domain.enumeration.BusinessPermission;
import hu.daniinc.reservation.repository.AppointmentRepository;
import hu.daniinc.reservation.repository.BusinessEmployeeRepository;
import hu.daniinc.reservation.repository.GuestRepository;
import hu.daniinc.reservation.service.GuestService;
import hu.daniinc.reservation.service.dto.AppointmentDTO;
import hu.daniinc.reservation.service.dto.GuestDTO;
import hu.daniinc.reservation.service.dto.GuestStatisticDTO;
import hu.daniinc.reservation.service.mapper.AppointmentMapper;
import hu.daniinc.reservation.service.mapper.GuestMapper;
import hu.daniinc.reservation.service.specifications.GuestSpecification;
import hu.daniinc.reservation.web.rest.errors.GeneralException;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link hu.daniinc.reservation.domain.Guest}.
 */
@Service
@Transactional
public class GuestServiceImpl implements GuestService {

    private static final Logger LOG = LoggerFactory.getLogger(GuestServiceImpl.class);

    private final GuestRepository guestRepository;

    private final GuestMapper guestMapper;
    private final BusinessEmployeeRepository businessEmployeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentMapper appointmentMapper;

    public GuestServiceImpl(
        GuestRepository guestRepository,
        GuestMapper guestMapper,
        BusinessEmployeeRepository businessEmployeeRepository,
        AppointmentRepository appointmentRepository,
        AppointmentMapper appointmentMapper
    ) {
        this.guestRepository = guestRepository;
        this.guestMapper = guestMapper;
        this.businessEmployeeRepository = businessEmployeeRepository;
        this.appointmentRepository = appointmentRepository;
        this.appointmentMapper = appointmentMapper;
    }

    @Override
    public GuestDTO save(Long businessId, GuestDTO guestDTO) {
        LOG.debug("Request to save Guest : {}", guestDTO);
        Guest guest = guestMapper.toEntity(guestDTO);
        if (guestRepository.findByEmailByBusinessId(guest.getEmail(), businessId).isPresent()) {
            throw new GeneralException("Guest already exists", "guest-already-exists", HttpStatus.CONFLICT);
        }
        BusinessEmployee be = businessEmployeeRepository
            .findByUserLoginAndBusinessId(businessId)
            .orElseThrow(() -> new GeneralException("business-employee-not-found", "business-employee-not-found", HttpStatus.NOT_FOUND));
        guest.setBusinessEmployee(be);
        guest = guestRepository.save(guest);
        return guestMapper.toDto(guest);
    }

    @Override
    public GuestDTO update(GuestDTO guestDTO, Long businessId) {
        LOG.debug("Request to update Guest : {}", guestDTO);
        Guest guest = getAccessibleGuest(guestDTO.getId(), businessId);
        guest.setName(guestDTO.getName());
        guest.setEmail(guestDTO.getEmail());
        guest.setPhoneNumber(guestDTO.getPhoneNumber());
        guest.setCanBook(guestDTO.getCanBook());
        guest = guestRepository.save(guest);
        return guestMapper.toDto(guest);
    }

    @Override
    public Optional<GuestDTO> partialUpdate(GuestDTO guestDTO, Long businessId) {
        LOG.debug("Request to partially update Guest : {}", guestDTO);

        return Optional.of(getAccessibleGuest(guestDTO.getId(), businessId))
            .map(existingGuest -> {
                if (guestDTO.getName() != null) existingGuest.setName(guestDTO.getName());
                if (guestDTO.getEmail() != null) existingGuest.setEmail(guestDTO.getEmail());
                if (guestDTO.getPhoneNumber() != null) existingGuest.setPhoneNumber(guestDTO.getPhoneNumber());
                if (guestDTO.getCanBook() != null) existingGuest.setCanBook(guestDTO.getCanBook());
                return existingGuest;
            })
            .map(guestRepository::save)
            .map(guestMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GuestDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Guests");
        return guestRepository.findAllByLoggedInUser(pageable).map(guestMapper::toDto);
    }

    /**
     *  Get all the guests where Appointment is {@code null}.
     *  @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<GuestDTO> findAllWhereAppointmentIsNull() {
        LOG.debug("Request to get all guests where Appointment is null");
        return StreamSupport.stream(guestRepository.findAll().spliterator(), false)
            .filter(guest -> guest.getAppointments() == null)
            .map(guestMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GuestDTO> findOneByGuestIdAndBusinessId(Long guestId, Long businessId) {
        LOG.debug("Request to get Guest by guestId and businessId : {}, {}", guestId, businessId);
        return guestRepository.findByGuestIdAndBusinessId(guestId, businessId).map(guestMapper::toDto);
    }

    @Override
    public void delete(Long id, Long businessId) {
        LOG.debug("Request to delete Guest : {}", id);
        guestRepository.delete(getAccessibleGuest(id, businessId));
    }

    private Guest getAccessibleGuest(Long guestId, Long businessId) {
        Guest guest = guestRepository
            .findByGuestIdAndBusinessId(guestId, businessId)
            .orElseThrow(() -> new GeneralException("Guest not found", "guest-not-found", HttpStatus.NOT_FOUND));
        BusinessEmployee employee = businessEmployeeRepository
            .findByUserLoginAndBusinessId(businessId)
            .orElseThrow(() -> new GeneralException("Employee not found", "employee-not-found", HttpStatus.FORBIDDEN));
        if (
            !Objects.equals(employee.getId(), guest.getBusinessEmployee().getId()) &&
            !employee.hasPermission(BusinessPermission.VIEW_ALL_GUESTS)
        ) {
            throw new AccessDeniedException("You cannot modify another employee's guest");
        }
        return guest;
    }

    @Override
    public List<GuestDTO> findAllBySearchString(Long businessId, String searchString) {
        return guestRepository.searchByName(businessId, searchString).stream().map(guestMapper::toDto).collect(Collectors.toList());
    }

    @Override
    public Page<GuestDTO> findAllByLoggedInUser(Pageable pageable) {
        LOG.debug("Request to get all Guests by logged in user");
        return guestRepository.findAllByLoggedInUser(pageable).map(guestMapper::toDto);
    }

    @Override
    public Page<GuestDTO> findAllWithSpecs(Long businessId, String filter, Long filterEmployeeId, Pageable pageable) {
        BusinessEmployee currentEmployee = businessEmployeeRepository
            .findByUserLoginAndBusinessId(businessId)
            .orElseThrow(() -> new AccessDeniedException("Nincs jogosultságod ehhez az üzlethez!"));

        // 2. Alap specifikáció összeállítása (biztonsági szűrővel)
        Specification<Guest> spec = GuestSpecification.filterForUser(filter, currentEmployee, filterEmployeeId);

        // 3. Opcionális extra szűrők
        if ("appointment-is-null".equals(filter)) {
            spec = spec.and(GuestSpecification.appointmentIsNull());
        }

        // 4. Lekérdezés és DTO-vá alakítás
        return guestRepository.findAll(spec, pageable).map(guestMapper::toDto);
    }

    @Override
    public List<GuestDTO> searchForGlobal(Long businessId, String query, int limit) {
        return findAllBySearchString(businessId, query).stream().limit(limit).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GuestStatisticDTO getGuestStatistic(Long guestId, Long businessId) {
        return new GuestStatisticDTO(
            appointmentRepository.countByGuestIdAndBusinessId(guestId, businessId, null),
            appointmentRepository.countByGuestIdAndBusinessId(guestId, businessId, AppointmentStatus.CANCELLED),
            2L,
            appointmentRepository.countByGuestIdAndBusinessId(guestId, businessId, AppointmentStatus.CONFIRMED),
            appointmentRepository.sumSpentByGuestIdAndBusinessId(guestId, businessId)
        );
    }

    @Override
    public AppointmentDTO findNextAppointmentForGuest(Long businessId, Long guestId) {
        if (!guestRepository.isGuestPartOfTheBusinessAndUserHasAccess(businessId, guestId)) {
            throw new GeneralException("no access", "no-acces-for-that-guest", HttpStatus.BAD_REQUEST);
        }

        Appointment appointment = appointmentRepository
            .findNextAppointmentByBusinessAndGuestId(businessId, guestId)
            .orElseThrow(() -> new GeneralException("no-appointment", "appointment-not-exists", HttpStatus.NOT_FOUND));

        return appointmentMapper.toDto(appointment);
    }

    @Override
    public Page<AppointmentDTO> findAllByGuestId(Long guestId, Long businessId, Pageable pageable) {
        if (!guestRepository.isGuestPartOfTheBusinessAndUserHasAccess(businessId, guestId)) {
            throw new GeneralException("no access", "no-acces-for-that-guest", HttpStatus.BAD_REQUEST);
        }

        return appointmentRepository.findAllByBusinessAndGuestId(businessId, guestId, pageable).map(appointmentMapper::toDto);
    }
}
