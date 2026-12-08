package com.travelplanner.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.travelplanner.auth.application.ViolatingAuthService;
import com.travelplanner.expense.application.ViolatingExpenseService;
import com.travelplanner.place.application.ConcretePlaceService;
import com.travelplanner.place.application.PlaceLookup;
import com.travelplanner.place.application.PlaceSummary;
import com.travelplanner.place.application.ViolatingPlaceService;
import com.travelplanner.shared.ViolatingSharedSupport;
import com.travelplanner.trip.api.ViolatingTripController;
import com.travelplanner.trip.application.AllowedTripService;
import com.travelplanner.trip.application.ViolatingTripContractConsumer;
import com.travelplanner.trip.application.ViolatingTripService;
import com.travelplanner.trip.domain.ViolatingTripDomain;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleArchitectureTest {

    private final Map<String, ArchRule> rules = ModuleArchitectureRules.all();

    @Test
    void productionCodeRespectsModuleAndLayerBoundaries() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.travelplanner");

        for (Map.Entry<String, ArchRule> entry : rules.entrySet()) {
            var result = entry.getValue().allowEmptyShould(true).evaluate(production);
            assertFalse(result.hasViolation(), entry.getKey() + ": " + result.getFailureReport());
        }
    }

    @Test
    void permittedApplicationContractUsesConstructorInjection() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                AllowedTripService.class, PlaceLookup.class, PlaceSummary.class);
        assertFalse(rules.get("trip uses only place application contracts")
                .allowEmptyShould(true).evaluate(classes).hasViolation());
        assertFalse(rules.get("no field injection").allowEmptyShould(true).evaluate(classes).hasViolation());
    }

    @Test
    void rulesRejectCrossModuleAndLayerViolations() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                ViolatingTripController.class, ViolatingTripService.class,
                ViolatingTripDomain.class, ViolatingPlaceService.class,
                ViolatingAuthService.class, ViolatingSharedSupport.class,
                ViolatingExpenseService.class, ViolatingTripContractConsumer.class);
        assertViolation("shared has no feature dependency", classes);
        assertViolation("auth owns identity", classes);
        assertViolation("place owns place data", classes);
        assertViolation("trip uses only place application contracts", classes);
        assertViolation("expense uses only trip application contracts", classes);
        assertViolation("domain is independent", classes);
        assertViolation("application is independent of delivery and persistence", classes);
        assertViolation("api has no persistence dependency", classes);
        assertViolation("no field injection", classes);
        assertViolation("no field Value injection", classes);
        assertViolation("no setter injection", classes);
        assertViolation("transactions stay in application", classes);
        assertViolation("transactional classes stay in application", classes);
    }

    @Test
    void tripMustUseAnInterfaceOrValueFromPlaceApplication() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                ViolatingTripContractConsumer.class, ConcretePlaceService.class);
        assertViolation("trip uses only place application contracts", classes);
    }

    private void assertViolation(String name, JavaClasses classes) {
        assertTrue(rules.get(name).allowEmptyShould(true).evaluate(classes).hasViolation(),
                () -> "Rule did not detect fixture: " + name);
    }
}
