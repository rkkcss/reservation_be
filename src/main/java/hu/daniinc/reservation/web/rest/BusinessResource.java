package hu.daniinc.reservation.web.rest;

import hu.daniinc.reservation.domain.enumeration.BusinessPermission;
import hu.daniinc.reservation.domain.enumeration.BusinessRole;
import hu.daniinc.reservation.domain.enumeration.BusinessTheme;
import hu.daniinc.reservation.repository.BusinessRepository;
import hu.daniinc.reservation.security.annotation.RequireBusinessRole;
import hu.daniinc.reservation.security.annotation.RequiredBusinessPermission;
import hu.daniinc.reservation.security.annotation.TenantBusiness;
import hu.daniinc.reservation.service.BusinessService;
import hu.daniinc.reservation.service.dto.BusinessAppearanceDTO;
import hu.daniinc.reservation.service.dto.BusinessDTO;
import hu.daniinc.reservation.service.dto.OnboardingCompleteDTO;
import hu.daniinc.reservation.service.dto.SlugCheckResponseDTO;
import hu.daniinc.reservation.web.rest.errors.BadRequestAlertException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link hu.daniinc.reservation.domain.Business}.
 */
@RestController
@RequestMapping("/api/businesses")
public class BusinessResource {

    private static final Logger LOG = LoggerFactory.getLogger(BusinessResource.class);

    private static final String ENTITY_NAME = "business";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final BusinessService businessService;

    private final BusinessRepository businessRepository;

    public BusinessResource(BusinessService businessService, BusinessRepository businessRepository) {
        this.businessService = businessService;
        this.businessRepository = businessRepository;
    }

    /**
     * {@code POST  /businesses} : Create a new business.
     *
     * @param businessDTO the businessDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new businessDTO, or with status {@code 400 (Bad Request)} if the business has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<BusinessDTO> createBusiness(@Valid @RequestBody BusinessDTO businessDTO) throws URISyntaxException {
        LOG.debug("REST request to save Business : {}", businessDTO);
        if (businessDTO.getId() != null) {
            throw new BadRequestAlertException("A new business cannot already have an ID", ENTITY_NAME, "idexists");
        }
        businessDTO = businessService.save(businessDTO);
        return ResponseEntity.created(new URI("/api/businesses/" + businessDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, businessDTO.getId().toString()))
            .body(businessDTO);
    }

    /**
     * {@code PUT  /businesses/:id} : Updates an existing business.
     *
     * @param id the id of the businessDTO to save.
     * @param businessDTO the businessDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated businessDTO,
     * or with status {@code 400 (Bad Request)} if the businessDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the businessDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    @RequireBusinessRole(BusinessRole.OWNER)
    public ResponseEntity<BusinessDTO> updateBusiness(
        @PathVariable(value = "id", required = false) final Long id,
        @TenantBusiness final Long businessId,
        @Valid @RequestBody BusinessDTO businessDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Business : {}, {}", id, businessDTO);
        if (businessDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, businessDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!businessRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        if (!Objects.equals(id, businessId)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Business access denied");
        }

        businessDTO = businessService.update(businessDTO, businessId);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, businessDTO.getId().toString()))
            .body(businessDTO);
    }

    /**
     * {@code PATCH  /businesses/:id} : Partial updates given fields of an existing business, field will ignore if it is null
     *
     * @param id the id of the businessDTO to save.
     * @param businessDTO the businessDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated businessDTO,
     * or with status {@code 400 (Bad Request)} if the businessDTO is not valid,
     * or with status {@code 404 (Not Found)} if the businessDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the businessDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    @RequireBusinessRole(BusinessRole.OWNER)
    public ResponseEntity<BusinessDTO> partialUpdateBusiness(
        @PathVariable(value = "id", required = false) final Long id,
        @TenantBusiness final Long businessId,
        @NotNull @RequestBody BusinessDTO businessDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update Business partially : {}, {}", id, businessDTO);
        if (businessDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, businessDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!businessRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        if (!Objects.equals(id, businessId)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Business access denied");
        }
        Optional<BusinessDTO> result = businessService.partialUpdate(businessDTO, businessId);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, businessDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /businesses} : get all the businesses.
     *
     * @param pageable the pagination information.
     * @param filter the filter of the request.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of businesses in body.
     */
    @GetMapping("")
    public ResponseEntity<List<BusinessDTO>> getAllBusinesses(
        @org.springdoc.core.annotations.ParameterObject Pageable pageable,
        @RequestParam(name = "filter", required = false) String filter
    ) {
        LOG.debug("REST request to get a page of Businesses");
        Page<BusinessDTO> page = businessService.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /businesses/:id} : get the "id" business.
     *
     * @param id the id of the businessDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the businessDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<BusinessDTO> getBusiness(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Business : {}", id);
        Optional<BusinessDTO> businessDTO = businessService.findOne(id);
        return ResponseUtil.wrapOrNotFound(businessDTO);
    }

    /**
     * {@code DELETE  /businesses/:id} : delete the "id" business.
     *
     * @param id the id of the businessDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    @RequireBusinessRole(BusinessRole.OWNER)
    public ResponseEntity<Void> deleteBusiness(@PathVariable("id") Long id, @TenantBusiness Long businessId) {
        LOG.debug("REST request to delete Business : {}", id);
        if (!Objects.equals(id, businessId)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Business access denied");
        }
        businessService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    //get business by logged in user
    @GetMapping("/private")
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<BusinessDTO> getBusinessPrivate(@TenantBusiness Long businessId) {
        LOG.debug("REST request to get Business owners");
        return ResponseEntity.status(HttpStatus.OK).body(businessService.getBusinessByLoggedInUser(businessId));
    }

    @PostMapping("/logo")
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<String> getBusinessLogo(
        @TenantBusiness Long businessId,
        @RequestBody BusinessAppearanceDTO businessAppearanceDTO
    ) {
        LOG.debug("REST request to change Business Logo : {}", businessAppearanceDTO.getLogo());
        businessService.changeBusinessLogo(businessAppearanceDTO.getLogo(), businessId);
        return ResponseEntity.ok().body(businessAppearanceDTO.getLogo());
    }

    @PostMapping("/theme")
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<BusinessTheme> changeBusinessTheme(
        @TenantBusiness Long businessId,
        @RequestBody BusinessAppearanceDTO businessAppearanceDTO
    ) {
        LOG.debug("REST request to change Business Theme : {}", businessAppearanceDTO.getTheme());
        businessService.changeBusinessThemeById(businessId, businessAppearanceDTO.getTheme());
        return ResponseEntity.ok().body(businessAppearanceDTO.getTheme());
    }

    @GetMapping("/by-slug/{slug}")
    public ResponseEntity<BusinessDTO> getBusinessBySlug(@PathVariable("slug") String slug) {
        LOG.debug("REST request to get Business by slug : {}", slug);
        return ResponseEntity.ok().body(businessService.findBySlug(slug));
    }

    @GetMapping("/check-slug")
    public ResponseEntity<SlugCheckResponseDTO> checkSlug(@RequestParam("slug") String slug) {
        SlugCheckResponseDTO response = businessService.checkSlugAvailability(slug);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/cover-image")
    @RequiredBusinessPermission(BusinessPermission.MANAGE_BUSINESS_SETTINGS)
    public ResponseEntity<?> uploadCoverImage(@TenantBusiness Long businessId, @RequestParam("file") MultipartFile file)
        throws IOException {
        return ResponseEntity.ok(businessService.uploadCoverImage(file, businessId));
    }
}
