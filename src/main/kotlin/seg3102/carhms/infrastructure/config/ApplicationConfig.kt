package seg3102.carhms.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import seg3102.carhms.application.services.DateTimeService
import seg3102.carhms.application.services.EmailService
import seg3102.carhms.application.services.IdentityService
import seg3102.carhms.application.services.NccTrailService
import seg3102.carhms.application.services.WeatherService
import seg3102.carhms.application.usecases.BrowseHikes
import seg3102.carhms.application.usecases.CancelHike
import seg3102.carhms.application.usecases.CancelSignUp
import seg3102.carhms.application.usecases.CloseHike
import seg3102.carhms.application.usecases.CreateHike
import seg3102.carhms.application.usecases.GenerateTrailUsageReport
import seg3102.carhms.application.usecases.RegisterHiker
import seg3102.carhms.application.usecases.SendHikeReminder
import seg3102.carhms.application.usecases.SignUpForHike
import seg3102.carhms.application.usecases.UpdateHiker
import seg3102.carhms.application.usecases.implementation.BrowseHikesImpl
import seg3102.carhms.application.usecases.implementation.CancelHikeImpl
import seg3102.carhms.application.usecases.implementation.CancelSignUpImpl
import seg3102.carhms.application.usecases.implementation.CloseHikeImpl
import seg3102.carhms.application.usecases.implementation.CreateHikeImpl
import seg3102.carhms.application.usecases.implementation.GenerateTrailUsageReportImpl
import seg3102.carhms.application.usecases.implementation.RegisterHikerImpl
import seg3102.carhms.application.usecases.implementation.SendHikeReminderImpl
import seg3102.carhms.application.usecases.implementation.SignUpForHikeImpl
import seg3102.carhms.application.usecases.implementation.UpdateHikerImpl
import seg3102.carhms.domain.common.DomainEventEmitter
import seg3102.carhms.domain.hike.facade.HikeFacade
import seg3102.carhms.domain.hike.facade.implementation.HikeFacadeImpl
import seg3102.carhms.domain.hike.factories.HikeFactory
import seg3102.carhms.domain.hike.repositories.HikeRepository
import seg3102.carhms.domain.hiker.facade.HikerFacade
import seg3102.carhms.domain.hiker.facade.implementation.HikerFacadeImpl
import seg3102.carhms.domain.hiker.factories.HikerFactory
import seg3102.carhms.domain.hiker.repositories.HikerRepository
import seg3102.carhms.domain.hiker.repositories.InvitationCodeRepository
import seg3102.carhms.domain.registration.facade.RegistrationFacade
import seg3102.carhms.domain.registration.facade.implementation.RegistrationFacadeImpl
import seg3102.carhms.domain.registration.factories.SignUpFactory
import seg3102.carhms.domain.registration.repositories.SignUpRepository
import seg3102.carhms.domain.trail.facade.TrailFacade
import seg3102.carhms.domain.trail.facade.implementation.TrailFacadeImpl
import seg3102.carhms.domain.trail.factories.TrailFactory
import seg3102.carhms.domain.trail.repositories.TrailRepository

/**
 * Racine de composition : les couches domaine et application n'ont aucune annotation Spring.
 * L'infrastructure injecte ici les implémentations (dépôts, fabriques, services) dans les façades et les cas d'utilisation.
 */
@Configuration
@EnableScheduling
class ApplicationConfig {

    // --- façades du domaine ----------------------------------------------------------------------

    @Bean
    fun hikeFacade(repository: HikeRepository, factory: HikeFactory, emitter: DomainEventEmitter): HikeFacade =
        HikeFacadeImpl(repository, factory, emitter)

    @Bean
    fun hikerFacade(
        repository: HikerRepository,
        codes: InvitationCodeRepository,
        factory: HikerFactory,
        emitter: DomainEventEmitter,
    ): HikerFacade = HikerFacadeImpl(repository, codes, factory, emitter)

    @Bean
    fun registrationFacade(
        repository: SignUpRepository,
        factory: SignUpFactory,
        emitter: DomainEventEmitter,
    ): RegistrationFacade = RegistrationFacadeImpl(repository, factory, emitter)

    @Bean
    fun trailFacade(repository: TrailRepository, factory: TrailFactory): TrailFacade =
        TrailFacadeImpl(repository, factory)

    // --- commandes de l'application ----------------------------------------------------------------

    @Bean
    fun browseHikes(hikes: HikeFacade, registrations: RegistrationFacade, trails: TrailFacade, hikers: HikerFacade): BrowseHikes =
        BrowseHikesImpl(hikes, registrations, trails, hikers)

    @Bean
    fun registerHiker(hikers: HikerFacade, identity: IdentityService, clock: DateTimeService): RegisterHiker =
        RegisterHikerImpl(hikers, identity, clock)

    @Bean
    fun signUpForHike(
        registrations: RegistrationFacade,
        hikes: HikeFacade,
        hikers: HikerFacade,
        email: EmailService,
        clock: DateTimeService,
    ): SignUpForHike = SignUpForHikeImpl(registrations, hikes, hikers, email, clock)

    @Bean
    fun cancelSignUp(
        registrations: RegistrationFacade,
        hikes: HikeFacade,
        email: EmailService,
        clock: DateTimeService,
    ): CancelSignUp = CancelSignUpImpl(registrations, hikes, email, clock)

    @Bean
    fun updateHiker(hikers: HikerFacade, identity: IdentityService, clock: DateTimeService): UpdateHiker =
        UpdateHikerImpl(hikers, identity, clock)

    @Bean
    fun closeHike(hikes: HikeFacade, clock: DateTimeService): CloseHike = CloseHikeImpl(hikes, clock)

    @Bean
    fun sendHikeReminder(
        hikes: HikeFacade,
        registrations: RegistrationFacade,
        trails: TrailFacade,
        weather: WeatherService,
        email: EmailService,
        clock: DateTimeService,
    ): SendHikeReminder = SendHikeReminderImpl(hikes, registrations, trails, weather, email, clock)

    @Bean
    fun createHike(
        hikes: HikeFacade,
        trails: TrailFacade,
        hikers: HikerFacade,
        ncc: NccTrailService,
        clock: DateTimeService,
    ): CreateHike = CreateHikeImpl(hikes, trails, hikers, ncc, clock)

    @Bean
    fun cancelHike(
        hikes: HikeFacade,
        registrations: RegistrationFacade,
        trails: TrailFacade,
        hikers: HikerFacade,
        identity: IdentityService,
        email: EmailService,
        clock: DateTimeService,
    ): CancelHike = CancelHikeImpl(hikes, registrations, trails, hikers, identity, email, clock)

    @Bean
    fun generateTrailUsageReport(
        hikes: HikeFacade,
        registrations: RegistrationFacade,
        trails: TrailFacade,
        clock: DateTimeService,
    ): GenerateTrailUsageReport = GenerateTrailUsageReportImpl(hikes, registrations, trails, clock)
}
