package hu.daniinc.reservation.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hu.daniinc.reservation.domain.Business;
import hu.daniinc.reservation.domain.enumeration.OnboardingSteps;
import hu.daniinc.reservation.repository.BusinessEmployeeRepository;
import hu.daniinc.reservation.repository.BusinessRepository;
import hu.daniinc.reservation.service.BusinessService;
import hu.daniinc.reservation.service.CloudinaryImageUploader;
import hu.daniinc.reservation.service.SubscriptionService;
import hu.daniinc.reservation.service.UserService;
import hu.daniinc.reservation.service.WorkingHoursService;
import hu.daniinc.reservation.service.dto.OnboardingImagesRequestDTO;
import hu.daniinc.reservation.service.mapper.BusinessEmployeeMapper;
import hu.daniinc.reservation.service.mapper.BusinessMapper;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class OnboardingServiceImplTest {

    @Mock
    private BusinessRepository businessRepository;

    @Mock
    private BusinessService businessService;

    @Mock
    private UserService userService;

    @Mock
    private BusinessEmployeeRepository businessEmployeeRepository;

    @Mock
    private BusinessMapper businessMapper;

    @Mock
    private WorkingHoursService workingHoursService;

    @Mock
    private CloudinaryImageUploader cloudinaryImageUploader;

    @Mock
    private BusinessEmployeeMapper businessEmployeeMapper;

    @Mock
    private SubscriptionService subscriptionService;

    private OnboardingServiceImpl onboardingService;

    @BeforeEach
    void setUp() {
        onboardingService = new OnboardingServiceImpl(
            businessRepository,
            businessService,
            userService,
            businessEmployeeRepository,
            businessMapper,
            workingHoursService,
            cloudinaryImageUploader,
            businessEmployeeMapper,
            subscriptionService
        );
    }

    @Test
    void onboardingImagesUploadCompletesWhenOnlyBannerIsUploaded() throws Exception {
        Business business = new Business();
        business.setId(42L);
        business.setLogo("existing-logo");
        business.setLogoPublicId("existing-logo-public-id");

        MockMultipartFile banner = new MockMultipartFile("bannerImage", "banner.jpg", "image/jpeg", new byte[] { 1 });
        OnboardingImagesRequestDTO dto = new OnboardingImagesRequestDTO(banner, null);

        when(businessRepository.getByLoggedInUserAndBusinessId(42L)).thenReturn(Optional.of(business));
        when(cloudinaryImageUploader.uploadAndReplace(any(), eq("business/42/banner"), eq(null))).thenReturn(
            new CloudinaryImageUploader.UploadResult("new-banner", "new-banner-public-id")
        );

        onboardingService.onboardingImagesUpload(dto, 42L);

        assertThat(business.getBannerUrl()).isEqualTo("new-banner");
        assertThat(business.getBannerPublicId()).isEqualTo("new-banner-public-id");
        assertThat(business.getLogo()).isEqualTo("existing-logo");
        assertThat(business.getLogoPublicId()).isEqualTo("existing-logo-public-id");
        assertThat(business.getOnboardingStep()).isEqualTo(OnboardingSteps.COMPLETED);
        assertThat(business.getOnboardingCompleted()).isTrue();
        verify(businessRepository).save(business);
    }
}
