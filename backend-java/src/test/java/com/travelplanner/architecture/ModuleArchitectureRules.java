package com.travelplanner.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.base.DescribedPredicate;
import jakarta.persistence.Entity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

final class ModuleArchitectureRules {

    private static final String ROOT = "com.travelplanner.";
    private static final String[] FEATURES = {
            ROOT + "auth..", ROOT + "place..", ROOT + "trip..", ROOT + "expense.."
    };
    private static final String[] MODULES = {
            ROOT + "auth..", ROOT + "place..", ROOT + "trip..", ROOT + "expense..", ROOT + "shared.."
    };

    private ModuleArchitectureRules() {
    }

    static Map<String, ArchRule> all() {
        Map<String, ArchRule> rules = new LinkedHashMap<>();
        rules.put("shared has no feature dependency", noClasses().that().resideInAPackage(ROOT + "shared..")
                .should().dependOnClassesThat().resideInAnyPackage(FEATURES));
        rules.put("auth owns identity", noClasses().that().resideInAPackage(ROOT + "auth..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + "place..", ROOT + "trip..", ROOT + "expense.."));
        rules.put("place owns place data", noClasses().that().resideInAPackage(ROOT + "place..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + "auth..", ROOT + "trip..", ROOT + "expense.."));
        rules.put("trip uses only place application contracts", classes().that().resideInAPackage(ROOT + "trip..")
                .should().onlyDependOnClassesThat(allowedDependencies("trip", "place")));
        rules.put("expense uses only trip application contracts", classes().that().resideInAPackage(ROOT + "expense..")
                .should().onlyDependOnClassesThat(allowedDependencies("expense", "trip")));

        rules.put("domain is independent", noClasses().that().resideInAnyPackage(featureLayers("domain"))
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..api..", "..application..", "..infrastructure.."));
        rules.put("application is independent of delivery and persistence", noClasses().that()
                .resideInAnyPackage(featureLayers("application"))
                .should().dependOnClassesThat().resideInAnyPackage("..api..", "..infrastructure.."));
        rules.put("api has no persistence dependency", noClasses().that().resideInAnyPackage(featureLayers("api"))
                .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..", "jakarta.persistence..",
                        "org.springframework.data..", "javax.sql.."));
        rules.put("infrastructure has no delivery dependency", noClasses().that()
                .resideInAnyPackage(featureLayers("infrastructure"))
                .should().dependOnClassesThat().resideInAnyPackage("..api.."));

        rules.put("no field injection", NO_CLASSES_SHOULD_USE_FIELD_INJECTION);
        rules.put("no field Value injection", noFields().should().beAnnotatedWith(Value.class));
        rules.put("no setter injection", noMethods().that().areDeclaredInClassesThat()
                .resideInAnyPackage(MODULES).should().beAnnotatedWith(Autowired.class));
        rules.put("transactions stay in application", methods().that().areAnnotatedWith(Transactional.class)
                .and().areDeclaredInClassesThat().resideInAnyPackage(MODULES)
                .should().beDeclaredInClassesThat().resideInAnyPackage(featureLayers("application")));
        rules.put("transactional classes stay in application", classes().that().resideInAnyPackage(MODULES)
                .and().areAnnotatedWith(Transactional.class)
                .should().resideInAnyPackage(featureLayers("application")));
        rules.put("JPA entities stay in infrastructure", classes().that().resideInAnyPackage(MODULES)
                .and().areAnnotatedWith(Entity.class).should().resideInAnyPackage(featureLayers("infrastructure")));
        rules.put("Spring Data repositories stay in infrastructure", classes().that().resideInAnyPackage(MODULES)
                .and().areAssignableTo(Repository.class)
                .should().resideInAnyPackage(featureLayers("infrastructure")));
        return rules;
    }

    private static String[] featureLayers(String layer) {
        return new String[]{ROOT + "auth." + layer + "..", ROOT + "place." + layer + "..",
                ROOT + "trip." + layer + "..", ROOT + "expense." + layer + ".."};
    }

    private static DescribedPredicate<JavaClass> allowedDependencies(String source, String target) {
        return new DescribedPredicate<>("own module, shared, or " + target + " application interface/value") {
            @Override
            public boolean test(JavaClass type) {
                String name = type.getPackageName();
                if (!name.startsWith(ROOT)) {
                    return true;
                }
                if (inPackage(name, ROOT + source) || inPackage(name, ROOT + "shared")) {
                    return true;
                }
                return inPackage(name, ROOT + target + ".application")
                        && (type.isInterface() || type.isRecord() || type.isEnum());
            }
        };
    }

    private static boolean inPackage(String packageName, String root) {
        return packageName.equals(root) || packageName.startsWith(root + ".");
    }
}
