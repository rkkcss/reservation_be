package hu.daniinc.reservation.web.rest;

import hu.daniinc.reservation.repository.GuestRepository;
import hu.daniinc.reservation.security.annotation.TenantBusiness;
import hu.daniinc.reservation.service.GuestService;
import hu.daniinc.reservation.service.dto.AppointmentDTO;
import hu.daniinc.reservation.service.dto.GuestDTO;
import hu.daniinc.reservation.service.dto.GuestStatisticDTO;
import hu.daniinc.reservation.web.rest.errors.BadRequestAlertException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link hu.daniinc.reservation.domain.Guest}.
 */
@RestController
@RequestMapping("/api/guests")
public class GuestResource {

    private static final Logger LOG = LoggerFactory.getLogger(GuestResource.class);

    private static final String ENTITY_NAME = "guest";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final GuestService guestService;

    private final GuestRepository guestRepository;

    public GuestResource(GuestService guestService, GuestRepository guestRepository) {
        this.guestService = guestService;
        this.guestRepository = guestRepository;
    }

    /**
     * {@code POST  /guests} : Create a new guest.
     *
     * @param guestDTO the guestDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new guestDTO, or with status {@code 400 (Bad Request)} if the guest has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<GuestDTO> createGuest(@TenantBusiness Long businessId, @Valid @RequestBody GuestDTO guestDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save Guest : {}", guestDTO);
        if (guestDTO.getId() != null) {
            throw new BadRequestAlertException("A new guest cannot already have an ID", ENTITY_NAME, "idexists");
        }
        guestDTO = guestService.save(businessId, guestDTO);
        return ResponseEntity.created(new URI("/api/guests/" + guestDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, guestDTO.getId().toString()))
            .body(guestDTO);
    }

    /**
     * {@code PUT  /guests/:id} : Updates an existing guest.
     *
     * @param id the id of the guestDTO to save.
     * @param guestDTO the guestDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated guestDTO,
     * or with status {@code 400 (Bad Request)} if the guestDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the guestDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<GuestDTO> updateGuest(
        @PathVariable(value = "id", required = false) final Long id,
        @TenantBusiness final Long businessId,
        @Valid @RequestBody GuestDTO guestDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Guest : {}, {}", id, guestDTO);
        if (guestDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, guestDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!guestRepository.findByGuestIdAndBusinessId(id, businessId).isPresent()) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        guestDTO = guestService.update(guestDTO, businessId);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, guestDTO.getId().toString()))
            .body(guestDTO);
    }

    /**
     * {@code PATCH  /guests/:id} : Partial updates given fields of an existing guest, field will ignore if it is null
     *
     * @param id the id of the guestDTO to save.
     * @param guestDTO the guestDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated guestDTO,
     * or with status {@code 400 (Bad Request)} if the guestDTO is not valid,
     * or with status {@code 404 (Not Found)} if the guestDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the guestDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<GuestDTO> partialUpdateGuest(
        @PathVariable(value = "id", required = false) final Long id,
        @TenantBusiness final Long businessId,
        @NotNull @RequestBody GuestDTO guestDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update Guest partially : {}, {}", id, guestDTO);
        if (guestDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, guestDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!guestRepository.findByGuestIdAndBusinessId(id, businessId).isPresent()) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<GuestDTO> result = guestService.partialUpdate(guestDTO, businessId);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, guestDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /guests} : get all the guests.
     *
     * @param pageable the pagination information.
     * @param filter the filter of the request.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of guests in body.
     */
    @GetMapping("/business/{businessId}")
    public ResponseEntity<List<GuestDTO>> getAllGuests(
        @ParameterObject Pageable pageable,
        @PathVariable(value = "businessId") Long businessId,
        @TenantBusiness Long tenantBusinessId,
        @RequestParam(name = "filter", required = false) String filter,
        @RequestParam(name = "employeeSearchParam") String employeeSearchParam
    ) {
        if (!Objects.equals(businessId, tenantBusinessId)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Business access denied");
        }
        LOG.debug("REST request to get a page of Guests for business: {}", tenantBusinessId);
        Long employeeId = null;
        if (!"all".equalsIgnoreCase(employeeSearchParam)) {
            try {
                employeeId = Long.parseLong(employeeSearchParam);
            } catch (NumberFormatException e) {
                LOG.warn("Invalid employeeSearchParam: {}, defaulting to 'all'", employeeSearchParam);
            }
        }
        Page<GuestDTO> page = guestService.findAllWithSpecs(tenantBusinessId, filter, employeeId, pageable);

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);

        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /guests/:id} : get the "id" guest.
     *
     * @param id the id of the guestDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the guestDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<GuestDTO> getGuest(@PathVariable("id") Long guestId, @TenantBusiness Long businessId) {
        LOG.debug("REST request to get Guest by guestId and businessId : {} {}", guestId, businessId);
        Optional<GuestDTO> guestDTO = guestService.findOneByGuestIdAndBusinessId(guestId, businessId);
        return ResponseUtil.wrapOrNotFound(guestDTO);
    }

    /**
     * {@code DELETE  /guests/:id} : delete the "id" guest.
     *
     * @param id the id of the guestDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGuest(@PathVariable("id") Long id, @TenantBusiness Long businessId) {
        LOG.debug("REST request to delete Guest : {}", id);
        guestService.delete(id, businessId);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    @GetMapping("/business/{businessId}/search")
    public ResponseEntity<List<GuestDTO>> searchGuests(
        @PathVariable("businessId") Long businessId,
        @TenantBusiness Long tenantBusinessId,
        @RequestParam String searchString
    ) {
        if (!Objects.equals(businessId, tenantBusinessId)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Business access denied");
        }
        LOG.debug("REST request to search Guests : {}", searchString);
        return ResponseEntity.status(HttpStatus.OK).body(guestService.findAllBySearchString(tenantBusinessId, searchString));
    }

    @GetMapping("/{id}/statistics")
    public ResponseEntity<GuestStatisticDTO> getGuestStatistics(@PathVariable("id") Long guestId, @TenantBusiness Long businessId) {
        GuestStatisticDTO result = guestService.getGuestStatistic(guestId, businessId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{guestId}/next-appointment")
    public ResponseEntity<AppointmentDTO> getNextAppointment(@PathVariable Long guestId, @TenantBusiness Long businessId) {
        AppointmentDTO nextAppointment = guestService.findNextAppointmentForGuest(businessId, guestId);

        if (nextAppointment == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(nextAppointment);
    }

    @GetMapping("/{guestId}/appointments")
    public ResponseEntity<List<AppointmentDTO>> getAllAppointments(
        Pageable pageable,
        @PathVariable Long guestId,
        @TenantBusiness Long businessId
    ) {
        Page<AppointmentDTO> page = guestService.findAllByGuestId(guestId, businessId, pageable);

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    @GetMapping("/{id}/statistics")
    public ResponseEntity<GuestStatisticDTO> getGuestStatistics(@PathVariable("id") Long guestId, @TenantBusiness Long businessId) {
        GuestStatisticDTO result = guestService.getGuestStatistic(guestId, businessId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{guestId}/next-appointment")
    public ResponseEntity<AppointmentDTO> getNextAppointment(@PathVariable Long guestId, @TenantBusiness Long businessId) {
        AppointmentDTO nextAppointment = guestService.findNextAppointmentForGuest(businessId, guestId);

        if (nextAppointment == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(nextAppointment);
    }

    @GetMapping("/{guestId}/appointments")
    public ResponseEntity<List<AppointmentDTO>> getAllAppointments(
        Pageable pageable,
        @PathVariable Long guestId,
        @TenantBusiness Long businessId
    ) {
        Page<AppointmentDTO> page = guestService.findAllByGuestId(guestId, businessId, pageable);

        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }
}
