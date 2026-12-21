package hu.daniinc.reservation.service;

import hu.daniinc.reservation.domain.enumeration.BusinessTheme;
import hu.daniinc.reservation.domain.enumeration.OnboardingSteps;
import hu.daniinc.reservation.service.dto.BusinessDTO;
import hu.daniinc.reservation.service.dto.OnboardingCompleteDTO;
import hu.daniinc.reservation.service.dto.SlugCheckResponseDTO;
import java.io.IOException;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service Interface for managing {@link hu.daniinc.reservation.domain.Business}.
 */
public interface BusinessService {
    /**
     * Save a business.
     *
     * @param businessDTO the entity to save.
     * @return the persisted entity.
     */
    BusinessDTO save(BusinessDTO businessDTO);

    /**
     * Updates a business.
     *
     * @param businessDTO the entity to update.
     * @return the persisted entity.
     */
    BusinessDTO update(BusinessDTO businessDTO, Long businessId);

    /**
     * Partially updates a business.
     *
     * @param businessDTO the entity to update partially.
     * @return the persisted entity.
     */
    Optional<BusinessDTO> partialUpdate(BusinessDTO businessDTO, Long businessId);

    /**
     * Get all the businesses.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    Page<BusinessDTO> findAll(Pageable pageable);

    /**
     * Get the "id" business.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    Optional<BusinessDTO> findOne(Long id);

    /**
     * Delete the "id" business.
     *
     * @param id the id of the entity.
     */
    void delete(Long id);

    BusinessDTO getBusinessByLoggedInUser(Long businessId);

    void changeBusinessLogo(String logo, Long businessId);

    void changeBusinessThemeById(Long businessId, BusinessTheme theme);

    BusinessDTO findBySlug(String slug);

    BusinessDTO findByCustomDomain(String domain);

    SlugCheckResponseDTO checkSlugAvailability(String slug);

    BusinessDTO uploadCoverImage(MultipartFile file, Long businessId) throws IOException;
}
