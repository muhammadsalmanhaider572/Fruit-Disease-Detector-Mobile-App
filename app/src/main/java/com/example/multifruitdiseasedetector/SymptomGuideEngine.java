package com.example.multifruitdiseasedetector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Transparent, local symptom-matching guide. It does not inspect image pixels or claim AI confidence.
 */
final class SymptomGuideEngine {
    static final class Crop {
        final String id, name, emoji, description;
        Crop(String id, String name, String emoji, String description) {
            this.id = id; this.name = name; this.emoji = emoji; this.description = description;
        }
    }

    static final class Symptom {
        final String id, label;
        Symptom(String id, String label) { this.id = id; this.label = label; }
    }

    static final class Disease {
        final String id, cropId, name, description, sourceLabel, sourceUrl;
        final List<String> signs, precautions, care;
        Disease(String id, String cropId, String name, String description, String sourceLabel,
                String sourceUrl, List<String> signs, List<String> precautions, List<String> care) {
            this.id = id; this.cropId = cropId; this.name = name; this.description = description;
            this.sourceLabel = sourceLabel; this.sourceUrl = sourceUrl;
            this.signs = signs; this.precautions = precautions; this.care = care;
        }
    }

    static final class Diagnosis {
        final String cropId, severity;
        final Disease primary;
        final List<Disease> alternatives;
        final List<String> observedSigns;
        final int matchedSigns;
        final boolean needsExpert;

        Diagnosis(String cropId, String severity, Disease primary, List<Disease> alternatives,
                  List<String> observedSigns, int matchedSigns, boolean needsExpert) {
            this.cropId = cropId; this.severity = severity; this.primary = primary;
            this.alternatives = alternatives; this.observedSigns = observedSigns;
            this.matchedSigns = matchedSigns; this.needsExpert = needsExpert;
        }
    }

    private static final List<Crop> CROPS = Arrays.asList(
            new Crop("apple", "Apple", "🍎", "Apple fruit symptoms"),
            new Crop("mango", "Mango", "🥭", "Mango fruit symptoms"),
            new Crop("citrus", "Citrus", "🍋", "Citrus fruit symptoms"),
            new Crop("grape", "Grape", "🍇", "Grape berry symptoms"),
            new Crop("pomegranate", "Pomegranate", "🔴", "Pomegranate fruit symptoms"),
            new Crop("strawberry", "Strawberry", "🍓", "Strawberry fruit symptoms"),
            new Crop("tomato", "Tomato", "🍅", "Tomato fruit symptoms")
    );

    private static final List<Disease> DISEASES = new ArrayList<>();
    static {
        add("apple_scab", "apple", "Apple scab",
                "Dark, rough scab marks on apples can be consistent with apple scab, especially after wet weather.",
                "UC IPM · Apple scab", "https://ipm.ucanr.edu/agriculture/apple/apple-scab/",
                signs("olive_spots", "dark_fruit_scabs", "leaf_yellowing"),
                care("Remove fallen infected leaves and fruit from around the tree.",
                        "Keep the canopy open and water at soil level when practical.",
                        "Ask a local fruit specialist about a season-specific plan if symptoms return."),
                precautions("Collect and dispose of infected debris; do not leave it under the tree.",
                        "Check nearby trees after prolonged wet weather."));
        add("apple_powdery", "apple", "Powdery mildew",
                "White superficial growth may affect young shoots and leaves and distort new growth.",
                "UC IPM · Apple powdery mildew", "https://ipm.ucanr.edu/agriculture/apple/powdery-mildew/",
                signs("white_powder", "distorted_growth", "leaf_curl"),
                care("Prune infected shoot tips during the appropriate dormant or early-spring period.",
                        "Improve light and airflow through careful canopy pruning.",
                        "Get local advice before applying any crop-protection product."),
                precautions("Inspect new growth regularly.",
                        "Avoid dense, poorly ventilated growth."));
        add("apple_fireblight", "apple", "Possible fire blight",
                "Blackened shoots or a hooked shoot tip can be a warning sign. Similar damage can have other causes.",
                "UC IPM · Apple guidelines", "https://ipm.ucanr.edu/agriculture/apple/",
                signs("blackened_shoots", "distorted_growth", "fruit_drop"),
                care("Avoid pruning in wet conditions and disinfect tools between cuts.",
                        "Contact a local extension or plant-health professional promptly for confirmation."),
                precautions("Do not move suspect cuttings or plant material to another orchard.",
                        "Monitor nearby trees for new symptoms."));
        add("mango_anthracnose", "mango", "Anthracnose-like symptoms",
                "Dark, sunken lesions on mango skin can be consistent with anthracnose, especially in warm, wet conditions.",
                "UF/IFAS Extension · Mango anthracnose", "https://blogs.ifas.ufl.edu/stlucieco/2023/02/14/mango-anthracnose-and-its-management/",
                signs("sunken_dark_lesions", "black_leaf_spots", "blossom_blight"),
                care("Remove badly affected fruit and fallen diseased material.",
                        "Prune to improve airflow and allow foliage to dry sooner.",
                        "Wet-weather disease management varies by region; ask a local mango specialist."),
                precautions("Avoid overhead watering where possible.",
                        "Harvest and handle fruit carefully; separate visibly damaged fruit."));
        add("mango_powdery", "mango", "Powdery mildew",
                "White powdery growth on young leaves or flowers may accompany blossom damage or poor fruit set.",
                "UF/IFAS Extension · Mango resources", "https://edis.ifas.ufl.edu/",
                signs("white_powder", "blossom_blight", "fruit_drop"),
                care("Remove severely affected plant debris and improve canopy airflow.",
                        "Ask an agricultural extension professional about locally suitable controls."),
                precautions("Inspect flowers and new growth during dry days with humid nights.",
                        "Avoid excessive nitrogen that produces overly dense growth."));
        add("mango_blackspot", "mango", "Possible bacterial black spot",
                "Raised dark lesions with a yellow margin on mango fruit can resemble bacterial spot, but field confirmation is important.",
                "UF/IFAS Extension · Mango resources", "https://edis.ifas.ufl.edu/",
                signs("yellow_halo_lesions", "black_leaf_spots", "fruit_cracks"),
                care("Avoid working among wet plants and sanitize tools after handling affected branches.",
                        "Remove badly affected fallen debris and seek local confirmation."),
                precautions("Reduce leaf wetness and avoid moving suspect plant material."));
        add("citrus_canker", "citrus", "Citrus canker warning signs",
                "Raised corky lesions with a yellow halo can be consistent with citrus canker. There is no cure; reporting and movement rules vary by location.",
                "USDA APHIS · Citrus canker", "https://www.aphis.usda.gov/plant-pests-diseases/citrus-diseases/citrus-canker",
                signs("raised_halo_lesions", "water_soaked_spots", "fruit_drop"),
                care("Do not move suspect plants, cuttings or fruit to another area.",
                        "Contact your local agriculture or plant-health office for identification and local rules.",
                        "Do not apply a chemical based on this guide alone."),
                precautions("Disinfect tools and avoid handling wet foliage.",
                        "Keep suspect material separate until a qualified person advises you."));
        add("citrus_greening", "citrus", "Possible citrus greening (HLB)",
                "Small, misshapen or unevenly colored citrus fruit can have several causes, including citrus greening (HLB). A professional diagnosis is essential.",
                "USDA APHIS · Citrus health", "https://www.aphis.usda.gov/plant-pests-diseases/citrus-diseases",
                signs("mottled_yellow_leaves", "small_cracked_fruit", "fruit_drop"),
                care("Arrange a professional inspection; do not use this symptom guide as confirmation.",
                        "Keep records of affected branches and avoid moving plant material."),
                precautions("Check the underside of leaves for pests and note whether symptoms are uneven across the canopy."));
        add("citrus_greasy", "citrus", "Greasy spot-like symptoms",
                "Yellow leaf spots or dark greasy-looking areas can be associated with several citrus leaf problems.",
                "UF/IFAS Extension · Citrus resources", "https://edis.ifas.ufl.edu/",
                signs("oily_yellow_spots", "leaf_yellowing", "fruit_drop"),
                care("Collect fallen leaves and improve airflow around the canopy.",
                        "Ask a local citrus specialist to distinguish disease from nutrient or pest stress."),
                precautions("Avoid prolonged leaf wetness and monitor new flushes."));
        add("grape_downy", "grape", "Downy mildew-like symptoms",
                "Soft, discolored grape berries after wet weather can be consistent with downy mildew damage.",
                "University of Maryland Extension · Downy mildew", "https://extension.umd.edu/resource/downy-mildew-management",
                signs("oily_yellow_spots", "white_underleaf_growth", "fruit_rot"),
                care("Remove fallen infected leaves and berries and improve airflow.",
                        "Seek local vineyard advice quickly during wet weather; disease can spread rapidly."),
                precautions("Keep vines trained and avoid overhead irrigation.",
                        "Inspect leaf undersides after humid or rainy periods."));
        add("grape_powdery", "grape", "Powdery mildew",
                "White or silver powder on grape berries can be consistent with powdery mildew.",
                "UC IPM · Grape powdery mildew", "https://ipm.ucanr.edu/agriculture/grape/powdery-mildew/",
                signs("white_powder", "fruit_cracks", "distorted_growth"),
                care("Open the canopy for sunlight and airflow without excessive leaf removal.",
                        "Ask a local viticulture specialist about timing and resistance-safe controls."),
                precautions("Inspect clusters and leaf surfaces frequently.",
                        "Avoid relying on one pesticide mode of action."));
        add("grape_blackrot", "grape", "Black rot-like symptoms",
                "Dark, shriveled grape berries can be consistent with black rot or other fruit rots.",
                "University of Minnesota Extension · Grape health", "https://extension.umn.edu/garden-and-home/yard-and-garden/gardening-minnesota/growing-grapes-home-garden",
                signs("black_mummified_berries", "dark_fruit_scabs", "black_leaf_spots"),
                care("Remove mummified berries and infected debris from the vine and ground.",
                        "Improve airflow and ask a local grape specialist for confirmation."),
                precautions("Do not leave mummified fruit hanging in the canopy.",
                        "Check neighboring vines for similar symptoms."));
        add("pomegranate_blight", "pomegranate", "Possible bacterial blight",
                "Dark, water-soaked lesions or cracking on pomegranate fruit can occur with bacterial blight, though other disorders can look similar.",
                "ICAR-NRCP · Pomegranate FAQ", "https://publications.nrcpomegranate.in/wp-content/uploads/2025/09/FAQ-English.pdf",
                signs("water_soaked_spots", "black_leaf_spots", "fruit_cracks"),
                care("Remove affected fallen fruit and plant debris; do not dump it near the orchard.",
                        "Avoid handling wet plants and get local confirmation before treatment."),
                precautions("Disinfect tools and reduce splash spread.",
                        "Use an integrated local management plan rather than a single spray."));
        add("pomegranate_rot", "pomegranate", "Fruit rot or storage damage",
                "Soft dark areas or internal rot may result from disease, injury or storage conditions.",
                "ICAR-NRCP · Pomegranate resources", "https://nrcpomegranate.icar.gov.in/",
                signs("fruit_rot", "soft_watery_rot", "fruit_cracks"),
                care("Remove and discard rotten fruit; do not store it with healthy fruit.",
                        "Keep harvested fruit dry, cool and well ventilated.",
                        "Have recurring orchard symptoms assessed by a local specialist."),
                precautions("Handle fruit gently and avoid wet storage."));
        add("strawberry_graymold", "strawberry", "Gray mold (Botrytis) signs",
                "Softening fruit with gray fuzzy growth, especially after damp conditions, is consistent with gray mold.",
                "Penn State Extension · Strawberry gray mold", "https://extension.psu.edu/strawberry-disease-gray-mold",
                signs("gray_fuzz", "fruit_rot", "blossom_blight"),
                care("Remove rotting berries and dead leaves promptly.",
                        "Improve spacing and airflow; keep fruit off damp soil where practical.",
                        "For commercial crops, ask a local extension professional about resistance-aware controls."),
                precautions("Harvest ripe fruit frequently and keep it dry.",
                        "Do not leave diseased berries in the row."));
        add("strawberry_powdery", "strawberry", "Powdery mildew",
                "White powder on leaves or fruit and curled leaf edges can be consistent with strawberry powdery mildew.",
                "Penn State Extension · Strawberry powdery mildew", "https://extension.psu.edu/powdery-mildew-of-strawberries-in-home-fruit-plantings",
                signs("white_powder", "leaf_curl", "purple_leaf_underside"),
                care("Remove badly affected leaves and improve airflow.",
                        "Ask a local extension office before selecting a treatment."),
                precautions("Avoid overcrowding and inspect the leaf undersides."));
        add("strawberry_anthracnose", "strawberry", "Anthracnose-like fruit rot",
                "Sunken dark lesions on berries during warm, wet weather can be consistent with anthracnose.",
                "Penn State Extension · Strawberry disease management", "https://extension.psu.edu/strategies-for-effective-management-of-botrytis-and-anthracnose-fruit-rot-in-strawberries",
                signs("sunken_dark_lesions", "fruit_rot", "fruit_cracks"),
                care("Remove affected berries and avoid splashing water onto fruit.",
                        "Increase airflow and get local advice if the problem spreads."),
                precautions("Keep tools and harvest containers clean."));
        add("tomato_earlyblight", "tomato", "Early blight-like symptoms",
                "Brown leaf spots with visible rings and yellowing on older leaves can be consistent with early blight.",
                "University of Minnesota Extension · Early blight", "https://extension.umn.edu/agriculture/specialty-crops/vegetable-farming/disease-management/early-blight-tomato-and-potato",
                signs("target_rings", "leaf_yellowing", "black_leaf_spots"),
                care("Prune affected lower leaves carefully and sanitize tools.",
                        "Dispose of infected debris away from the crop.",
                        "Water at the soil surface and rotate crop locations where possible."),
                precautions("Avoid wetting foliage late in the day.",
                        "Use clean transplants and monitor lower leaves."));
        add("tomato_bacterialspot", "tomato", "Bacterial spot-like symptoms",
                "Small raised lesions or scabs on tomato fruit can be consistent with bacterial spot.",
                "University of Minnesota Extension · Tomato disease management", "https://extension.umn.edu/plant-diseases/tomato-diseases",
                signs("yellow_halo_lesions", "water_soaked_spots", "fruit_scabs"),
                care("Avoid handling wet plants and sanitize tools.",
                        "Remove severely affected debris and seek local confirmation."),
                precautions("Use clean seed or transplants and reduce splash dispersal."));
        add("tomato_lateblight", "tomato", "Possible late blight",
                "Fast-spreading water-soaked dark lesions or rot on tomato fruit need prompt expert attention.",
                "University of Minnesota Extension · Tomato disease management", "https://extension.umn.edu/plant-diseases/tomato-diseases",
                signs("water_soaked_spots", "white_underleaf_growth", "soft_watery_rot"),
                care("Separate affected fruit and contact a local agriculture specialist promptly.",
                        "Avoid moving plant material from the affected area."),
                precautions("Inspect nearby plants daily during cool, wet weather.",
                        "Do not rely on a single photo or symptom for confirmation."));
    }

    private static void add(String id, String crop, String name, String description, String sourceLabel,
                            String sourceUrl, List<String> signs, List<String> care, List<String> precautions) {
        DISEASES.add(new Disease(id, crop, name, description, sourceLabel, sourceUrl, signs, precautions, care));
    }

    private static List<String> signs(String... ids) { return Arrays.asList(ids); }
    private static List<String> care(String... items) { return Arrays.asList(items); }
    private static List<String> precautions(String... items) { return Arrays.asList(items); }

    static List<Crop> crops() { return CROPS; }

    static Crop crop(String id) {
        for (Crop crop : CROPS) if (crop.id.equals(id)) return crop;
        return CROPS.get(0);
    }

    static List<Disease> diseasesForCrop(String cropId) {
        List<Disease> result = new ArrayList<>();
        for (Disease disease : DISEASES) {
            if (disease.cropId.equals(cropId) && isFruitDisease(disease.id)) result.add(disease);
        }
        return result;
    }

    private static boolean isFruitDisease(String id) {
        switch (id) {
            case "apple_scab":
            case "mango_anthracnose": case "mango_blackspot":
            case "citrus_canker": case "citrus_greening":
            case "grape_downy": case "grape_powdery": case "grape_blackrot":
            case "pomegranate_blight": case "pomegranate_rot":
            case "strawberry_graymold": case "strawberry_anthracnose":
            case "tomato_bacterialspot": case "tomato_lateblight":
                return true;
            default:
                return false;
        }
    }

    static boolean isFruitSymptom(String id) {
        switch (id) {
            case "dark_fruit_scabs": case "fruit_drop": case "sunken_dark_lesions":
            case "fruit_cracks": case "small_cracked_fruit": case "fruit_rot":
            case "black_mummified_berries": case "gray_fuzz": case "fruit_scabs":
            case "soft_watery_rot": case "raised_halo_lesions": case "white_powder":
            case "water_soaked_spots": case "yellow_halo_lesions":
                return true;
            default:
                return false;
        }
    }

    static Disease disease(String id) {
        for (Disease disease : DISEASES) if (disease.id.equals(id)) return disease;
        return null;
    }

    static List<Symptom> symptomsForCrop(String cropId) {
        Set<String> ids = new LinkedHashSet<>();
        for (Disease disease : DISEASES) {
            if (disease.cropId.equals(cropId)) ids.addAll(disease.signs);
        }
        List<Symptom> result = new ArrayList<>();
        for (String id : ids) if (isFruitSymptom(id)) result.add(new Symptom(id, symptomLabel(id)));
        return result;
    }

    static String symptomLabel(String id) {
        switch (id) {
            case "olive_spots": return "Olive or dark spots on leaves";
            case "dark_fruit_scabs": return "Dark, rough or scabby fruit marks";
            case "leaf_yellowing": return "Leaves turning yellow";
            case "white_powder": return "White powdery growth on fruit";
            case "distorted_growth": return "New leaves or shoots look distorted";
            case "leaf_curl": return "Leaves curling or cupping";
            case "blackened_shoots": return "Shoots or tips turning black";
            case "fruit_drop": return "Young fruit dropping early";
            case "sunken_dark_lesions": return "Sunken dark lesions on fruit";
            case "black_leaf_spots": return "Dark spots on leaves";
            case "blossom_blight": return "Flowers or blossoms turning brown";
            case "yellow_halo_lesions": return "Raised fruit lesions with a yellow halo";
            case "fruit_cracks": return "Fruit cracking or splitting";
            case "water_soaked_spots": return "Water-soaked lesions on fruit";
            case "mottled_yellow_leaves": return "Uneven yellow mottling on leaves";
            case "small_cracked_fruit": return "Small or misshapen fruit";
            case "oily_yellow_spots": return "Yellow oily-looking spots";
            case "white_underleaf_growth": return "White fuzzy growth under leaves";
            case "black_mummified_berries": return "Dark, shriveled berries remain on vine";
            case "fruit_rot": return "Fruit becoming soft or rotten";
            case "gray_fuzz": return "Gray fuzzy growth on fruit";
            case "purple_leaf_underside": return "Purple or reddish leaf undersides";
            case "target_rings": return "Brown leaf spots with visible rings";
            case "fruit_scabs": return "Raised rough lesions on fruit";
            case "soft_watery_rot": return "Soft water-soaked fruit rot";
            default:
                if (id.startsWith("other:")) {
                    try { return new String(android.util.Base64.decode(id.substring(6), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP), java.nio.charset.StandardCharsets.UTF_8); }
                    catch (IllegalArgumentException ignored) { return "Other fruit symptom"; }
                }
                return id.replace('_', ' ');
        }
    }

    static Diagnosis diagnose(String cropId, Set<String> selected, boolean widespread) {
        List<DiseaseScore> scores = new ArrayList<>();
        for (Disease disease : diseasesForCrop(cropId)) {
            int matches = 0;
            for (String sign : disease.signs) if (selected.contains(sign)) matches++;
            if (matches > 0) scores.add(new DiseaseScore(disease, matches));
        }
        scores.sort(Comparator.comparingInt((DiseaseScore s) -> s.matches).reversed()
                .thenComparingInt(s -> s.disease.signs.size()));
        Disease primary = scores.isEmpty() ? null : scores.get(0).disease;
        List<Disease> alternatives = new ArrayList<>();
        for (int i = 1; i < scores.size() && alternatives.size() < 2; i++) alternatives.add(scores.get(i).disease);
        List<String> observed = new ArrayList<>();
        for (String sign : selected) observed.add(symptomLabel(sign));
        String severity = widespread || selected.size() >= 4 ? "High attention"
                : selected.size() >= 2 ? "Monitor closely" : "Early signs";
        return new Diagnosis(cropId, severity, primary, alternatives, observed, scores.isEmpty() ? 0 : scores.get(0).matches,
                widespread || selected.size() >= 4);
    }

    static Diagnosis restore(String cropId, String diseaseId, String severity, List<String> symptomIds) {
        if (diseaseId == null) {
            List<String> labels = new ArrayList<>();
            for (String id : symptomIds) labels.add(symptomLabel(id));
            return new Diagnosis(cropId, severity, null, Collections.emptyList(), labels, 0,
                    "High attention".equals(severity));
        }
        Diagnosis recomputed = diagnose(cropId, new LinkedHashSet<>(symptomIds), "High attention".equals(severity));
        Disease savedDisease = disease(diseaseId);
        List<String> labels = new ArrayList<>();
        for (String id : symptomIds) labels.add(symptomLabel(id));
        return new Diagnosis(cropId, severity, savedDisease == null ? recomputed.primary : savedDisease,
                recomputed.alternatives, labels, recomputed.matchedSigns, "High attention".equals(severity));
    }

    private static final class DiseaseScore {
        final Disease disease;
        final int matches;
        DiseaseScore(Disease disease, int matches) { this.disease = disease; this.matches = matches; }
    }
}
