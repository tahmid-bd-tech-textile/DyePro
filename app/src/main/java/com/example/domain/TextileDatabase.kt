package com.example.domain

import com.example.model.AfterTreatmentType
import com.example.model.AuxiliarySuggestion
import com.example.model.BlendComponentSpec
import com.example.model.CombinedShadePreset
import com.example.model.DyeAvailability
import com.example.model.DyeQualityTier
import com.example.model.DyeSuggestion
import com.example.model.FiberCategory
import com.example.model.FiberOption
import com.example.model.ShadeSwatch

object TextileDatabase {

    val institutions: List<String> = listOf(
        "Bangladesh University of Textiles (BUTEX)",
        "Dhaka University of Engineering & Technology (DUET)",
        "Ahsanullah University of Science and Technology (AUST)",
        "National Institute of Textile Engineering and Research (NITER)",
        "Mawlana Bhashani Science and Technology University (MBSTU)",
        "Khulna University of Engineering & Technology (KUET)",
        "Bangladesh University of Business and Technology (BUBT)",
        "Southeast University (SEU)",
        "Daffodil International University (DIU)",
        "BGMEA University of Fashion & Technology (BUFT)",
        "Textile Engineering College, Chattogram (CTEC)",
        "Pabna Textile Engineering College (PTEC)",
    )

    val departmentCodes: List<String> = listOf(
        "WPE — Wet Process Engineering",
        "TE — Textile Engineering",
        "FE — Fabric Engineering",
        "YE — Yarn Engineering",
        "AE — Apparel Engineering",
        "DCE — Dyes & Chemical Engineering",
        "TEM — Textile Engineering & Management",
    )

    val fibers: List<FiberOption> = listOf(
        // A. Natural Fibers
        FiberOption(
            id = "cotton",
            name = "Cotton",
            category = FiberCategory.NATURAL,
            shortDescription = "Seed hair natural cellulosic fiber (90%+ cellulose); dyed with Reactive, Direct, Vat, or Sulphur dyes.",
            chemicalNature = "Natural Cellulose",
            iconKey = "cotton",
            defaultComponents = listOf(BlendComponentSpec("Cotton", 100.0, "Reactive Dyes", 10.0))
        ),
        FiberOption(
            id = "linen",
            name = "Linen / Flax",
            category = FiberCategory.NATURAL,
            shortDescription = "Bast cellulosic fiber with high crystallinity; requires thorough wetting and Reactive or Vat dyes.",
            chemicalNature = "Natural Bast Cellulose",
            iconKey = "linen",
            defaultComponents = listOf(BlendComponentSpec("Linen / Flax", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "jute",
            name = "Jute",
            category = FiberCategory.NATURAL,
            shortDescription = "Lignocellulosic bast fiber iconic to Bangladesh; compatible with Direct, Basic, and Reactive dyes.",
            chemicalNature = "Lignocellulose",
            iconKey = "jute",
            defaultComponents = listOf(BlendComponentSpec("Jute", 100.0, "Direct Dyes", 15.0))
        ),
        FiberOption(
            id = "hemp",
            name = "Hemp",
            category = FiberCategory.NATURAL,
            shortDescription = "Strong natural bast fiber; dyed similarly to flax using Reactive or Vat dye classes.",
            chemicalNature = "Natural Bast Cellulose",
            iconKey = "hemp",
            defaultComponents = listOf(BlendComponentSpec("Hemp", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "ramie",
            name = "Ramie",
            category = FiberCategory.NATURAL,
            shortDescription = "Lustrous natural bast cellulosic fiber with high wet strength; compatible with Reactive and Vat dyes.",
            chemicalNature = "Natural Bast Cellulose",
            iconKey = "ramie",
            defaultComponents = listOf(BlendComponentSpec("Ramie", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "wool",
            name = "Wool",
            category = FiberCategory.NATURAL,
            shortDescription = "Keratin protein fiber sensitive to alkali; dyed in acidic baths with Acid, Metal-Complex, or protein Reactive dyes.",
            chemicalNature = "Animal Protein (Keratin)",
            iconKey = "wool",
            defaultComponents = listOf(BlendComponentSpec("Wool", 100.0, "Acid Dyes", 20.0))
        ),
        FiberOption(
            id = "silk",
            name = "Silk",
            category = FiberCategory.NATURAL,
            shortDescription = "Fine fibroin protein filament; dyed gently at 80–90°C with Acid, Metal-Complex, or silk-compatible Reactive dyes.",
            chemicalNature = "Animal Protein (Fibroin)",
            iconKey = "silk",
            defaultComponents = listOf(BlendComponentSpec("Silk", 100.0, "Acid Dyes", 20.0))
        ),
        FiberOption(
            id = "coir",
            name = "Coir",
            category = FiberCategory.NATURAL,
            shortDescription = "Coarse lignocellulosic coconut husk fiber; dyed with Basic, Direct, or Acid dyes.",
            chemicalNature = "Lignocellulose",
            iconKey = "coir",
            defaultComponents = listOf(BlendComponentSpec("Coir", 100.0, "Basic / Cationic Dyes", 20.0))
        ),
        FiberOption(
            id = "sisal",
            name = "Sisal",
            category = FiberCategory.NATURAL,
            shortDescription = "Hard leaf lignocellulosic fiber; compatible with Direct and Basic dyes.",
            chemicalNature = "Lignocellulose",
            iconKey = "sisal",
            defaultComponents = listOf(BlendComponentSpec("Sisal", 100.0, "Direct Dyes", 20.0))
        ),
        FiberOption(
            id = "kapok",
            name = "Kapok",
            category = FiberCategory.NATURAL,
            shortDescription = "Hollow waxy seed fiber; requires mild scouring/wetting before Direct or Reactive dyeing.",
            chemicalNature = "Lignocellulose",
            iconKey = "kapok",
            defaultComponents = listOf(BlendComponentSpec("Kapok", 100.0, "Direct Dyes", 20.0))
        ),

        // B. Synthetic Fibers
        FiberOption(
            id = "polyester",
            name = "Polyester",
            category = FiberCategory.SYNTHETIC,
            shortDescription = "Hydrophobic polyethylene terephthalate (PET) fiber; dyed exclusively with Disperse dyes (HTHP 130°C or Carrier).",
            chemicalNature = "Synthetic Polyester (PET)",
            iconKey = "polyester",
            defaultComponents = listOf(BlendComponentSpec("Polyester", 100.0, "Disperse Dyes", 10.0))
        ),
        FiberOption(
            id = "nylon",
            name = "Nylon / Polyamide",
            category = FiberCategory.SYNTHETIC,
            shortDescription = "Polyamide 6 or 6,6 with terminal amine groups; dyed with Acid, Metal-Complex, or Disperse (pale shades).",
            chemicalNature = "Synthetic Polyamide",
            iconKey = "nylon",
            defaultComponents = listOf(BlendComponentSpec("Nylon / Polyamide", 100.0, "Acid Dyes", 15.0))
        ),
        FiberOption(
            id = "acrylic",
            name = "Acrylic",
            category = FiberCategory.SYNTHETIC,
            shortDescription = "Polyacrylonitrile fiber with anionic dye sites; dyed with Basic / Cationic dyes above Tg (~80°C).",
            chemicalNature = "Synthetic Polyacrylonitrile",
            iconKey = "acrylic",
            defaultComponents = listOf(BlendComponentSpec("Acrylic", 100.0, "Basic / Cationic Dyes", 15.0))
        ),
        FiberOption(
            id = "polypropylene",
            name = "Polypropylene",
            category = FiberCategory.SYNTHETIC,
            shortDescription = "Hydrophobic polyolefin; standard PP is mass-colored, while dye-modified PP accepts selected Disperse/Acid dyes.",
            chemicalNature = "Synthetic Polyolefin",
            iconKey = "polypropylene",
            defaultComponents = listOf(BlendComponentSpec("Polypropylene", 100.0, "Disperse Dyes", 15.0))
        ),
        FiberOption(
            id = "elastane",
            name = "Elastane / Spandex",
            category = FiberCategory.SYNTHETIC,
            shortDescription = "Segmented polyurethane elastomeric filament; heat-sensitive (<=100°C), accepts Acid or Disperse dyes.",
            chemicalNature = "Synthetic Polyurethane",
            iconKey = "elastane",
            defaultComponents = listOf(BlendComponentSpec("Elastane / Spandex", 100.0, "Acid Dyes", 15.0))
        ),
        FiberOption(
            id = "modacrylic",
            name = "Modacrylic",
            category = FiberCategory.SYNTHETIC,
            shortDescription = "Flame-retardant acrylonitrile copolymer (35–85% AN); dyed with Basic / Cationic or Disperse dyes.",
            chemicalNature = "Synthetic Acrylonitrile Copolymer",
            iconKey = "modacrylic",
            defaultComponents = listOf(BlendComponentSpec("Modacrylic", 100.0, "Basic / Cationic Dyes", 15.0))
        ),

        // C. Blended Fibers (each component receives an independent recipe workspace)
        FiberOption(
            id = "pc_blend",
            name = "Polyester / Cotton (PC)",
            category = FiberCategory.BLENDED,
            shortDescription = "Classic 65/35 workwear & shirting blend. Requires separate Disperse (Polyester) & Reactive/Vat (Cotton) recipes.",
            chemicalNature = "Synthetic + Natural Cellulose Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Polyester", 65.0, "Disperse Dyes", 10.0),
                BlendComponentSpec("Cotton", 35.0, "Reactive Dyes", 10.0)
            )
        ),
        FiberOption(
            id = "cvc_blend",
            name = "Cotton / Polyester (CVC)",
            category = FiberCategory.BLENDED,
            shortDescription = "Chief Value Cotton (60/40) knit & fleece blend. Independent Cotton (Reactive) & Polyester (Disperse) baths.",
            chemicalNature = "Natural Cellulose + Synthetic Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Cotton", 60.0, "Reactive Dyes", 10.0),
                BlendComponentSpec("Polyester", 40.0, "Disperse Dyes", 10.0)
            )
        ),
        FiberOption(
            id = "pv_blend",
            name = "Polyester / Viscose (PV)",
            category = FiberCategory.BLENDED,
            shortDescription = "Suiting blend (65/35) combining PET with regenerated cellulosic Viscose. Separate Disperse & Reactive recipes.",
            chemicalNature = "Synthetic + Regenerated Cellulose Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Polyester", 65.0, "Disperse Dyes", 10.0),
                BlendComponentSpec("Viscose Rayon", 35.0, "Reactive Dyes", 12.0)
            )
        ),
        FiberOption(
            id = "vp_blend",
            name = "Viscose / Polyester (VP)",
            category = FiberCategory.BLENDED,
            shortDescription = "Viscose-rich drape blend (65/35). Separate Viscose (Reactive) and Polyester (Disperse) stages.",
            chemicalNature = "Regenerated Cellulose + Synthetic Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Viscose Rayon", 65.0, "Reactive Dyes", 12.0),
                BlendComponentSpec("Polyester", 35.0, "Disperse Dyes", 10.0)
            )
        ),
        FiberOption(
            id = "cv_blend",
            name = "Cotton / Viscose (CV)",
            category = FiberCategory.BLENDED,
            shortDescription = "Cellulosic blend (50/50) where Viscose has higher dye affinity than Cotton; track per-component uptake.",
            chemicalNature = "Natural + Regenerated Cellulose Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Cotton", 50.0, "Reactive Dyes", 10.0),
                BlendComponentSpec("Viscose Rayon", 50.0, "Reactive Dyes", 10.0)
            )
        ),
        FiberOption(
            id = "pw_blend",
            name = "Polyester / Wool (PW)",
            category = FiberCategory.BLENDED,
            shortDescription = "Tailoring blend (55/45). Separate carrier/low-temp Disperse for Polyester & Acid/Metal-Complex for Wool.",
            chemicalNature = "Synthetic + Protein Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Polyester", 55.0, "Disperse Dyes", 12.0),
                BlendComponentSpec("Wool", 45.0, "Acid Dyes", 15.0)
            )
        ),
        FiberOption(
            id = "nyco_blend",
            name = "Nylon / Cotton (NyCo)",
            category = FiberCategory.BLENDED,
            shortDescription = "Durable ripstop blend (50/50). Independent Acid/Metal-Complex (Nylon) & Reactive/Vat (Cotton) recipes.",
            chemicalNature = "Polyamide + Natural Cellulose Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Nylon / Polyamide", 50.0, "Acid Dyes", 12.0),
                BlendComponentSpec("Cotton", 50.0, "Reactive Dyes", 10.0)
            )
        ),
        FiberOption(
            id = "pce_triblend",
            name = "Polyester / Cotton / Elastane (Tri-Blend)",
            category = FiberCategory.BLENDED,
            shortDescription = "3-component stretch blend (63/35/2) with independent fiber weight & stage control.",
            chemicalNature = "Tri-Fiber Stretch Blend",
            iconKey = "blend",
            defaultComponents = listOf(
                BlendComponentSpec("Polyester", 63.0, "Disperse Dyes", 10.0),
                BlendComponentSpec("Cotton", 35.0, "Reactive Dyes", 10.0),
                BlendComponentSpec("Elastane / Spandex", 2.0, "Acid Dyes", 10.0)
            )
        ),

        // D. Regenerated Fibers (distinct from petroleum-derived synthetic fibers)
        FiberOption(
            id = "viscose",
            name = "Viscose Rayon",
            category = FiberCategory.REGENERATED,
            shortDescription = "Man-made regenerated cellulose from wood pulp (not petrochemical); higher dye uptake with Reactive or Direct dyes.",
            chemicalNature = "Regenerated Cellulose",
            iconKey = "regenerated",
            defaultComponents = listOf(BlendComponentSpec("Viscose Rayon", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "modal",
            name = "Modal",
            category = FiberCategory.REGENERATED,
            shortDescription = "High-wet-modulus regenerated cellulose (beechwood pulp); excellent luster with Reactive & Direct dyes.",
            chemicalNature = "Regenerated Cellulose (HWM)",
            iconKey = "regenerated",
            defaultComponents = listOf(BlendComponentSpec("Modal", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "lyocell",
            name = "Lyocell (Tencel)",
            category = FiberCategory.REGENERATED,
            shortDescription = "Closed-loop NMMO regenerated cellulose; control fibrillation during Reactive or Direct wet processing.",
            chemicalNature = "Regenerated Cellulose (Solvent-Spun)",
            iconKey = "regenerated",
            defaultComponents = listOf(BlendComponentSpec("Lyocell (Tencel)", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "cupro",
            name = "Cupro",
            category = FiberCategory.REGENERATED,
            shortDescription = "Cuprammonium regenerated cellulose from cotton linters; silky handle, dyed with Reactive or Direct dyes.",
            chemicalNature = "Regenerated Cellulose",
            iconKey = "regenerated",
            defaultComponents = listOf(BlendComponentSpec("Cupro", 100.0, "Reactive Dyes", 12.0))
        ),
        FiberOption(
            id = "acetate",
            name = "Cellulose Acetate",
            category = FiberCategory.REGENERATED,
            shortDescription = "Secondary cellulose diacetate (semi-synthetic ester); dyed with Disperse dyes at <=85°C to avoid delustering.",
            chemicalNature = "Regenerated Cellulose Ester",
            iconKey = "regenerated",
            defaultComponents = listOf(BlendComponentSpec("Cellulose Acetate", 100.0, "Disperse Dyes", 15.0))
        ),
        FiberOption(
            id = "triacetate",
            name = "Cellulose Triacetate",
            category = FiberCategory.REGENERATED,
            shortDescription = "Fully acetylated cellulose ester; dyed with Disperse dyes at 110–120°C or with carrier.",
            chemicalNature = "Regenerated Cellulose Ester",
            iconKey = "regenerated",
            defaultComponents = listOf(BlendComponentSpec("Cellulose Triacetate", 100.0, "Disperse Dyes", 15.0))
        ),
    )

    val solidShades: List<ShadeSwatch> = listOf(
        ShadeSwatch("Red", "#C82333", "Red"),
        ShadeSwatch("Yellow", "#EAB308", "Yellow"),
        ShadeSwatch("Blue", "#1D4ED8", "Blue"),
        ShadeSwatch("Green", "#006A4E", "Green"),
        ShadeSwatch("Black", "#1C1F22", "Black"),
        ShadeSwatch("White", "#F4F6F5", "White"),
        ShadeSwatch("Orange", "#EA580C", "Orange"),
        ShadeSwatch("Pink", "#EC4899", "Pink"),
        ShadeSwatch("Purple", "#7E22CE", "Purple"),
        ShadeSwatch("Brown", "#78350F", "Brown"),
        ShadeSwatch("Grey", "#64748B", "Grey"),
        ShadeSwatch("Navy", "#172554", "Navy"),
        ShadeSwatch("Maroon", "#7F1D1D", "Maroon"),
        ShadeSwatch("Turquoise", "#0891B2", "Turquoise"),
        ShadeSwatch("Beige", "#D6C5A3", "Beige"),
        ShadeSwatch("Olive", "#4D7C0F", "Olive"),
        ShadeSwatch("Teal", "#0F766E", "Teal"),
        ShadeSwatch("Mustard", "#CA8A04", "Mustard"),
    )

    val combinedShadePresets: List<CombinedShadePreset> = listOf(
        CombinedShadePreset("Red + Yellow (Scarlet / Orange)", listOf("Red", "Yellow"), "#DF4E1B", "Warm trichromatic blend"),
        CombinedShadePreset("Blue + Red (Violet / Plum)", listOf("Blue", "Red"), "#6B21A8", "Balanced red-blue shade"),
        CombinedShadePreset("Yellow + Blue (Emerald / Kelly Green)", listOf("Yellow", "Blue"), "#0F766E", "Classic two-dye green"),
        CombinedShadePreset("Red + Black (Deep Burgundy / Wine)", listOf("Red", "Black"), "#581320", "Shaded dark red"),
        CombinedShadePreset("Blue + Black (Midnight Navy)", listOf("Blue", "Black"), "#162040", "Deepened navy formulation"),
        CombinedShadePreset("Yellow + Black (Dark Olive / Khaki)", listOf("Yellow", "Black"), "#5B5A1F", "Military olive/khaki"),
        CombinedShadePreset("Red + Yellow + Blue (Tri-Chrome Brown)", listOf("Red", "Yellow", "Blue"), "#6D4226", "Full trichromatic earth shade"),
        CombinedShadePreset("Turquoise + Yellow (Bright Parrot Green)", listOf("Turquoise", "Yellow"), "#10B981", "High-brilliance reactive green"),
    )

    val dyeSuggestions: List<DyeSuggestion> = listOf(
        // Reactive Dyes (Cellulosic: Cotton, Linen, Hemp, Ramie, Viscose, Modal, Lyocell, Cupro, Jute)
        DyeSuggestion(
            id = "remazol_red_3bs",
            name = "Remazol Brilliant Red 3BS",
            dyeClass = "Reactive Dyes",
            suitableFibers = listOf("Cotton", "Linen / Flax", "Hemp", "Ramie", "Viscose Rayon", "Modal", "Lyocell (Tencel)", "Cupro", "Jute"),
            compatibleShades = listOf("Red", "Pink", "Maroon", "Orange", "Purple", "Brown"),
            applicationMethod = "Exhaust dyeing at 60°C with electrolyte (Glauber's salt / NaCl) and alkali (Soda Ash / NaOH).",
            processingInfo = "Bi-functional (VS + MCT) reactive dye offering good build-up and reproducibility in lab baths.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate (BDT/kg or USD/kg)",
            sourceReference = "DyStar Technical Data Sheet (Educational Reference)",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "novacron_yellow_fn2r",
            name = "Novacron Yellow FN-2R",
            dyeClass = "Reactive Dyes",
            suitableFibers = listOf("Cotton", "Linen / Flax", "Hemp", "Ramie", "Viscose Rayon", "Modal", "Lyocell (Tencel)", "Cupro"),
            compatibleShades = listOf("Yellow", "Orange", "Green", "Beige", "Olive", "Mustard", "Brown"),
            applicationMethod = "Warm exhaust dyeing at 60°C with salt + soda ash fixation.",
            processingInfo = "High-fixation trichromatic yellow with reliable leveling across cotton and regenerated cellulose.",
            supplier = "Huntsman / Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Archroma Cellulose Dyeing Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "remazol_black_b",
            name = "Remazol Black B (Reactive Black 5)",
            dyeClass = "Reactive Dyes",
            suitableFibers = listOf("Cotton", "Linen / Flax", "Hemp", "Ramie", "Viscose Rayon", "Modal", "Lyocell (Tencel)", "Cupro"),
            compatibleShades = listOf("Black", "Navy", "Grey", "Blue"),
            applicationMethod = "Vinyl sulphone exhaust at 60°C; requires strong wash-off & soaping for wet fastness.",
            processingInfo = "Industry-standard workhorse reactive black & shading component in textile labs.",
            supplier = "DyStar / Multi-Supplier",
            qualityTier = DyeQualityTier.STANDARD,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "C.I. Reactive Black 5 Lab Standard",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "remazol_turquoise_g",
            name = "Remazol Turquoise Blue G 133%",
            dyeClass = "Reactive Dyes",
            suitableFibers = listOf("Cotton", "Viscose Rayon", "Modal", "Lyocell (Tencel)", "Linen / Flax"),
            compatibleShades = listOf("Turquoise", "Teal", "Green", "Blue"),
            applicationMethod = "Exhaust dyeing at 80°C (phthalocyanine reactive requires elevated fixation temp).",
            processingInfo = "Bright cyan-turquoise; add leveling & sequestering agent to prevent precipitation.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "C.I. Reactive Blue 21 Reference",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "synozol_navy_shf",
            name = "Synozol Navy Blue K-BF",
            dyeClass = "Reactive Dyes",
            suitableFibers = listOf("Cotton", "Viscose Rayon", "Modal", "Lyocell (Tencel)", "Linen / Flax"),
            compatibleShades = listOf("Navy", "Blue", "Black", "Purple"),
            applicationMethod = "Exhaust dyeing at 60°C with Glauber's salt and Soda Ash.",
            processingInfo = "Widely used in Bangladeshi knit dyeing labs for deep navy shades.",
            supplier = "Kisco (Kyung-In Synthetic)",
            qualityTier = DyeQualityTier.STANDARD,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Kisco Synozol Lab Shade Card",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),

        // Direct Dyes (Cellulosic & Jute/Sisal/Kapok)
        DyeSuggestion(
            id = "solophenyl_blue_fgle",
            name = "Solophenyl Blue FGLE (Direct Blue)",
            dyeClass = "Direct Dyes",
            suitableFibers = listOf("Cotton", "Viscose Rayon", "Modal", "Lyocell (Tencel)", "Jute", "Sisal", "Kapok", "Linen / Flax"),
            compatibleShades = listOf("Blue", "Navy", "Turquoise", "Green", "Grey"),
            applicationMethod = "Neutral exhaust at 90–95°C with Sodium Chloride or Glauber's salt; optional cationic fixing agent.",
            processingInfo = "Simple educational dyeing class for cellulosics and jute; moderate wash fastness unless fixed.",
            supplier = "Archroma / Huntsman",
            qualityTier = DyeQualityTier.ECONOMY,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Society of Dyers and Colourists (SDC) Handbook",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "direct_scarlet_4bs",
            name = "Direct Scarlet 4BS (C.I. Direct Red 23)",
            dyeClass = "Direct Dyes",
            suitableFibers = listOf("Cotton", "Viscose Rayon", "Jute", "Sisal", "Kapok", "Linen / Flax"),
            compatibleShades = listOf("Red", "Orange", "Pink", "Maroon"),
            applicationMethod = "Exhaust dyeing at 90°C with 10–20 g/L common salt.",
            processingInfo = "Classic university lab direct dye demonstrating salt-driven exhaustion.",
            supplier = "Multi-Supplier",
            qualityTier = DyeQualityTier.ECONOMY,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Textile Wet Processing Lab Manual",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.SOAPING)
        ),

        // Vat Dyes (High-fastness Cellulosic)
        DyeSuggestion(
            id = "indanthren_blue_rsn",
            name = "Indanthren Blue RSN (Vat Blue 4)",
            dyeClass = "Vat Dyes",
            suitableFibers = listOf("Cotton", "Linen / Flax", "Hemp", "Ramie", "Viscose Rayon"),
            compatibleShades = listOf("Blue", "Navy", "Teal"),
            applicationMethod = "Vatting (NaOH + Sodium Hydrosulphite at 50–60°C), exhaust dyeing, followed by Oxidation & Soaping.",
            processingInfo = "Exceptional light, wash, and chlorine fastness. Requires Reduction (vatting) + Oxidation + Soaping.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMERCIAL,
            priceNote = "Enter local supplier rate",
            sourceReference = "DyStar Indanthren Application Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.OXIDATION, AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "indanthren_olive_green_b",
            name = "Indanthren Olive Green B (Vat Green 3)",
            dyeClass = "Vat Dyes",
            suitableFibers = listOf("Cotton", "Linen / Flax", "Hemp", "Viscose Rayon"),
            compatibleShades = listOf("Green", "Olive", "Brown"),
            applicationMethod = "Alkaline reduction vatting (IN method), dyeing at 60°C, H₂O₂ oxidation, neutralization, boiling soaping.",
            processingInfo = "Benchmark military/workwear vat dye with superior fastness.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMERCIAL,
            priceNote = "Enter local supplier rate",
            sourceReference = "DyStar Vat Dyeing Reference",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.OXIDATION, AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),

        // Sulphur Dyes (Cellulosic heavy darks)
        DyeSuggestion(
            id = "diresul_black_r",
            name = "Diresul Black RDT (Sulphur Black 1)",
            dyeClass = "Sulphur Dyes",
            suitableFibers = listOf("Cotton", "Linen / Flax", "Viscose Rayon"),
            compatibleShades = listOf("Black", "Grey", "Navy", "Brown"),
            applicationMethod = "Alkaline reduction bath at 90–95°C, followed by H₂O₂/bromate Oxidation, Neutralization, and Soaping.",
            processingInfo = "Economical deep black for denim/twill; must be oxidized and neutralized properly to avoid tendering.",
            supplier = "Archroma",
            qualityTier = DyeQualityTier.ECONOMY,
            availability = DyeAvailability.COMMERCIAL,
            priceNote = "Enter local supplier rate",
            sourceReference = "Archroma Diresul Technical Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.OXIDATION, AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),

        // Disperse Dyes (Polyester, Acetate, Triacetate, Polypropylene-mod)
        DyeSuggestion(
            id = "dianix_red_e_fb",
            name = "Dianix Red E-FB (Disperse Red 60)",
            dyeClass = "Disperse Dyes",
            suitableFibers = listOf("Polyester", "Cellulose Acetate", "Cellulose Triacetate", "Polypropylene", "Elastane / Spandex"),
            compatibleShades = listOf("Red", "Pink", "Purple", "Maroon", "Orange"),
            applicationMethod = "HTHP exhaust at 130°C (pH 4.5–5.5 with Acetic Acid & Dispersing Agent) for PET; 80–85°C for Acetate.",
            processingInfo = "Low-to-medium energy anthraquinone disperse red with bright tone and good leveling.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "DyStar Dianix Technical Manual",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.REDUCTION, AfterTreatmentType.NEUTRALIZATION)
        ),
        DyeSuggestion(
            id = "foron_yellow_se_5r",
            name = "Foron Yellow SE-5R (Disperse Yellow)",
            dyeClass = "Disperse Dyes",
            suitableFibers = listOf("Polyester", "Cellulose Acetate", "Cellulose Triacetate", "Polypropylene"),
            compatibleShades = listOf("Yellow", "Orange", "Green", "Beige", "Mustard", "Olive", "Brown"),
            applicationMethod = "HTHP 130°C, pH 4.5–5.0 with dispersing and leveling agents.",
            processingInfo = "Medium-energy disperse yellow ideal for trichromatic polyester & PC blend recipes.",
            supplier = "Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Archroma Foron Shade Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.REDUCTION, AfterTreatmentType.NEUTRALIZATION)
        ),
        DyeSuggestion(
            id = "terasil_navy_xf",
            name = "Terasil Navy XF (High-Energy Disperse)",
            dyeClass = "Disperse Dyes",
            suitableFibers = listOf("Polyester", "Cellulose Triacetate"),
            compatibleShades = listOf("Navy", "Blue", "Black", "Teal", "Grey"),
            applicationMethod = "HTHP 130°C for 45–60 min; mandatory alkaline Reduction Clearing (NaOH + Hydrose at 70–80°C) for wash fastness.",
            processingInfo = "High wash-fastness navy for polyester sportswear and PC blends.",
            supplier = "Huntsman / Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Terasil XF Fastness Data Sheet",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.REDUCTION, AfterTreatmentType.NEUTRALIZATION)
        ),
        DyeSuggestion(
            id = "dianix_black_cc",
            name = "Dianix Black CC-R (Disperse Black)",
            dyeClass = "Disperse Dyes",
            suitableFibers = listOf("Polyester", "Cellulose Triacetate"),
            compatibleShades = listOf("Black", "Grey", "Navy", "Brown"),
            applicationMethod = "HTHP 130°C at pH 4.5–5.0, followed by Reduction Clearing and Acid Neutralization.",
            processingInfo = "High build-up disperse black with low staining after reduction clearing.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.STANDARD,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "DyStar Polyester Lab Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.REDUCTION, AfterTreatmentType.NEUTRALIZATION)
        ),

        // Acid & Metal-Complex Dyes (Nylon, Wool, Silk, Elastane)
        DyeSuggestion(
            id = "nylosan_red_e_bnl",
            name = "Nylosan Red E-BNL (Leveling Acid Dye)",
            dyeClass = "Acid Dyes",
            suitableFibers = listOf("Nylon / Polyamide", "Wool", "Silk", "Elastane / Spandex"),
            compatibleShades = listOf("Red", "Pink", "Maroon", "Orange", "Purple"),
            applicationMethod = "Exhaust dyeing at 95–98°C (85°C for Silk), pH 4.5–5.5 with Acetic Acid & Leveling Agent.",
            processingInfo = "Excellent migration and coverage of barré on polyamide 6/6,6 and protein fibers.",
            supplier = "Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Archroma Nylosan Technical Manual",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION)
        ),
        DyeSuggestion(
            id = "telon_blue_afn",
            name = "Telon Blue AFN (Acid Blue)",
            dyeClass = "Acid Dyes",
            suitableFibers = listOf("Nylon / Polyamide", "Wool", "Silk", "Elastane / Spandex"),
            compatibleShades = listOf("Blue", "Navy", "Turquoise", "Green", "Teal"),
            applicationMethod = "Weak acid bath (pH 5.0–6.0) with Sodium Acetate buffer & leveling agent at 95–98°C.",
            processingInfo = "Trichromatic acid blue with balanced exhaustion on nylon and wool.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "DyStar Telon Polyamide Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION)
        ),
        DyeSuggestion(
            id = "lanaset_black_b",
            name = "Lanaset Black B (1:2 Metal-Complex)",
            dyeClass = "Metal-Complex Dyes",
            suitableFibers = listOf("Wool", "Silk", "Nylon / Polyamide"),
            compatibleShades = listOf("Black", "Grey", "Navy", "Brown", "Maroon"),
            applicationMethod = "Exhaust at pH 4.5–5.0 with Acetic Acid + Glauber's Salt at 98°C (85–90°C for Silk).",
            processingInfo = "High wet and light fastness for wool, silk, and polyamide dark shades.",
            supplier = "Huntsman / Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMERCIAL,
            priceNote = "Enter local supplier rate",
            sourceReference = "Lanaset Protein Fiber Dyeing Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION)
        ),
        DyeSuggestion(
            id = "lanasol_red_6g",
            name = "Lanasol Red 6G (Protein Reactive)",
            dyeClass = "Reactive Dyes (Protein)",
            suitableFibers = listOf("Wool", "Silk"),
            compatibleShades = listOf("Red", "Pink", "Orange", "Maroon"),
            applicationMethod = "Acidic exhaust (pH 4.5–5.5) at 98°C followed by mild ammonia/bicarbonate after-treatment (pH 8.0–8.5).",
            processingInfo = "Covalent alpha-bromoacrylamide reactive dye engineered specifically for wool & silk wet fastness.",
            supplier = "Huntsman / Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.SPECIALTY,
            priceNote = "Enter local supplier rate",
            sourceReference = "Lanasol Wool Fastness Manual",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.NEUTRALIZATION, AfterTreatmentType.SOAPING)
        ),

        // Basic / Cationic Dyes (Acrylic, Modacrylic, Jute, Coir)
        DyeSuggestion(
            id = "astrazon_red_gtl",
            name = "Astrazon Red GTL-N (Cationic Red)",
            dyeClass = "Basic / Cationic Dyes",
            suitableFibers = listOf("Acrylic", "Modacrylic", "Jute", "Coir"),
            compatibleShades = listOf("Red", "Pink", "Maroon", "Orange", "Purple"),
            applicationMethod = "Acidic bath (pH 4.0–4.5 with Acetic Acid), cationic retarder + Glauber's salt, slow ramp above 80°C to 98°C.",
            processingInfo = "Bright cationic dye for polyacrylonitrile and lignocellulosic bast fibers.",
            supplier = "DyStar",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "DyStar Astrazon Acrylic Guide",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.SOAPING)
        ),
        DyeSuggestion(
            id = "maxilon_blue_grl",
            name = "Maxilon Blue GRL 300% (Cationic Blue)",
            dyeClass = "Basic / Cationic Dyes",
            suitableFibers = listOf("Acrylic", "Modacrylic", "Jute", "Coir"),
            compatibleShades = listOf("Blue", "Navy", "Turquoise", "Green", "Black"),
            applicationMethod = "pH 4.2–4.5 with Acetic Acid & Retarding Agent; controlled heating rate 1°C/min above 75°C.",
            processingInfo = "High-strength cationic blue with strong light fastness on acrylic yarns.",
            supplier = "Huntsman / Archroma",
            qualityTier = DyeQualityTier.HIGH,
            availability = DyeAvailability.COMMON_LAB,
            priceNote = "Enter local supplier rate",
            sourceReference = "Maxilon Cationic Dyeing Handbook",
            lastUpdated = "2026-01",
            recommendedAfterTreatments = listOf(AfterTreatmentType.SOAPING)
        ),
    )

    val auxiliaries: List<AuxiliarySuggestion> = listOf(
        AuxiliarySuggestion("Sequestering Agent", "Chelates Ca²⁺/Mg²⁺ hardness ions in lab water", 5.0, "0.5–1.5 g/L"),
        AuxiliarySuggestion("Wetting Agent", "Lowers surface tension for uniform liquor penetration", 5.0, "0.5–1.0 g/L"),
        AuxiliarySuggestion("Leveling Agent", "Controls dye strike rate and migration", 5.0, "0.5–2.0 g/L"),
        AuxiliarySuggestion("Dispersing Agent", "Keeps hydrophobic disperse dyes suspended in bath", 5.0, "1.0–2.0 g/L"),
        AuxiliarySuggestion("Anti-Foaming Agent", "Suppresses foam in high-agitation lab baths", 5.0, "0.2–0.5 g/L"),
        AuxiliarySuggestion("Anti-Creasing Agent", "Prevents rope marks and crease streaks", 5.0, "0.5–1.5 g/L"),
        AuxiliarySuggestion("Lubricating Agent", "Reduces fiber-to-fiber and machine friction", 5.0, "0.5–1.5 g/L"),
        AuxiliarySuggestion("Salt", "Electrolyte promoting cellulosic dye exhaustion", 20.0, "10–80 g/L"),
        AuxiliarySuggestion("Glauber's Salt", "Sodium sulphate decahydrate electrolyte", 20.0, "10–80 g/L"),
        AuxiliarySuggestion("Sodium Chloride", "Common salt electrolyte for reactive/direct dyeing", 20.0, "10–80 g/L"),
        AuxiliarySuggestion("Sodium Sulphate", "Anhydrous neutral electrolyte", 20.0, "10–60 g/L"),
        AuxiliarySuggestion("Sodium Carbonate", "Primary alkali (Soda Ash) for reactive dye fixation", 10.0, "5–20 g/L"),
        AuxiliarySuggestion("Soda Ash", "Alkali fixation agent (Sodium Carbonate)", 10.0, "5–20 g/L"),
        AuxiliarySuggestion("Caustic Soda (NaOH)", "Strong alkali for vatting / high-pH fixation", 10.0, "1–5 g/L"),
        AuxiliarySuggestion("Soda Bicarbonate", "Mild alkali buffer for cold-brand reactive dyes", 10.0, "5–15 g/L"),
        AuxiliarySuggestion("Acetic Acid", "Acid donor for pH 4.5–5.5 baths & neutralization", 5.0, "0.5–2.0 g/L"),
        AuxiliarySuggestion("Formic Acid", "Stronger organic acid for low-pH acid/metal-complex baths", 5.0, "0.5–1.5 g/L"),
        AuxiliarySuggestion("Buffer (Sodium Acetate)", "Stabilizes dyebath pH during exhaust cycle", 5.0, "0.5–1.5 g/L"),
        AuxiliarySuggestion("Fixing Agent", "Improves wet fastness of direct/reactive shades", 5.0, "1.0–3.0 g/L"),
        AuxiliarySuggestion("Soaping Agent", "Suspends unfixed hydrolyzed dye during wash-off", 5.0, "1.0–2.0 g/L"),
        AuxiliarySuggestion("Retarding Agent", "Controls rapid strike of cationic dyes on acrylic", 5.0, "0.5–2.0 g/L"),
        AuxiliarySuggestion("Carrier", "Swelling auxiliary for atmospheric polyester dyeing", 5.0, "1.0–3.0 g/L"),
        AuxiliarySuggestion("Sodium Hydrosulphite", "Reducing agent for vat dyeing & reduction clearing", 5.0, "2.0–4.0 g/L"),
        AuxiliarySuggestion("Hydrogen Peroxide", "Oxidizing agent for vat & sulphur dye development", 5.0, "1.0–3.0 g/L"),
    )

    fun afterTreatmentSuggestionsFor(type: AfterTreatmentType): List<AuxiliarySuggestion> = when (type) {
        AfterTreatmentType.REDUCTION -> listOf(
            AuxiliarySuggestion("Sodium Hydrosulphite (Sodium Dithionite)", "Primary reducing agent for disperse reduction clearing", 5.0, "2.0–3.0 g/L"),
            AuxiliarySuggestion("Sodium Hydroxide (Caustic Soda)", "Creates alkaline medium (pH 11–12) for reduction", 5.0, "1.5–2.5 g/L"),
            AuxiliarySuggestion("Soda Ash", "Milder alkali option for delicate reduction baths", 5.0, "2.0–3.0 g/L"),
            AuxiliarySuggestion("Dispersing Agent", "Prevents redeposition of cleared disperse oligomer", 5.0, "0.5–1.0 g/L"),
        )
        AfterTreatmentType.OXIDATION -> listOf(
            AuxiliarySuggestion("Hydrogen Peroxide (H₂O₂)", "Standard oxidizing agent for vat & sulphur dyes", 5.0, "1.0–2.5 g/L"),
            AuxiliarySuggestion("Sodium Perborate", "Solid mild oxidizer for vat & sulphur development", 5.0, "1.0–2.0 g/L"),
            AuxiliarySuggestion("Sodium Bromate", "Controlled oxidizing agent for sulphur dyes", 5.0, "1.0–2.0 g/L"),
            AuxiliarySuggestion("Acetic Acid", "pH regulator during peroxide/bromate oxidation", 5.0, "0.5–1.0 g/L"),
        )
        AfterTreatmentType.NEUTRALIZATION -> listOf(
            AuxiliarySuggestion("Acetic Acid", "Standard weak organic acid for post-alkali neutralization", 5.0, "0.5–1.5 g/L"),
            AuxiliarySuggestion("Formic Acid", "Concentrated acid neutralizer for residual alkali", 5.0, "0.3–1.0 g/L"),
            AuxiliarySuggestion("Citric Acid", "Odorless non-volatile organic acid neutralizer", 5.0, "0.5–1.5 g/L"),
            AuxiliarySuggestion("Acid Buffer", "Stabilizes final fabric pH at 6.5–7.0", 5.0, "0.5–1.0 g/L"),
        )
        AfterTreatmentType.SOAPING -> listOf(
            AuxiliarySuggestion("Soaping Agent", "Removes unfixed hydrolyzed dye & prevents back-staining", 5.0, "1.0–2.0 g/L"),
            AuxiliarySuggestion("Non-ionic Detergent", "Emulsifies surface impurities and loose dye", 5.0, "0.5–1.5 g/L"),
            AuxiliarySuggestion("Sequestering Agent", "Prevents calcium soap precipitation in wash bath", 5.0, "0.5–1.0 g/L"),
            AuxiliarySuggestion("Soda Ash", "Optional mild alkali during boiling vat soaping", 5.0, "1.0–2.0 g/L"),
        )
    }

    fun getFiberById(id: String): FiberOption? = fibers.firstOrNull { it.id == id }

    fun recommendDyesForComponent(
        fiberName: String,
        selectedColors: List<String>,
        shadeName: String,
    ): List<DyeSuggestion> {
        val fiberMatched = dyeSuggestions.filter { dye ->
            dye.suitableFibers.any { it.equals(fiberName, ignoreCase = true) }
        }
        val base = fiberMatched.ifEmpty { dyeSuggestions }
        val targetTokens = (selectedColors + shadeName.split(" ", "+", "/", ","))
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }
        if (targetTokens.isEmpty()) return base
        return base.sortedByDescending { dye ->
            val shadeMatch = dye.compatibleShades.count { cs ->
                targetTokens.any { token -> cs.lowercase().contains(token) || token.contains(cs.lowercase()) }
            }
            shadeMatch * 10 + when (dye.availability) {
                DyeAvailability.COMMON_LAB -> 3
                DyeAvailability.COMMERCIAL -> 2
                DyeAvailability.SPECIALTY -> 1
            }
        }
    }

    fun defaultAuxiliariesForDyeClass(dyeClass: String): List<Pair<String, Double>> = when {
        dyeClass.contains("Reactive", ignoreCase = true) && !dyeClass.contains("Protein", ignoreCase = true) -> listOf(
            "Sequestering Agent" to 1.0,
            "Wetting Agent" to 1.0,
            "Leveling Agent" to 1.0,
            "Glauber's Salt" to 40.0,
            "Soda Ash" to 10.0,
        )
        dyeClass.contains("Disperse", ignoreCase = true) -> listOf(
            "Dispersing Agent" to 1.5,
            "Leveling Agent" to 1.0,
            "Acetic Acid" to 1.0,
            "Sequestering Agent" to 0.5,
        )
        dyeClass.contains("Acid", ignoreCase = true) || dyeClass.contains("Metal-Complex", ignoreCase = true) -> listOf(
            "Leveling Agent" to 1.0,
            "Acetic Acid" to 1.0,
            "Glauber's Salt" to 5.0,
        )
        dyeClass.contains("Basic", ignoreCase = true) || dyeClass.contains("Cationic", ignoreCase = true) -> listOf(
            "Acetic Acid" to 1.0,
            "Retarding Agent" to 1.0,
            "Glauber's Salt" to 5.0,
        )
        dyeClass.contains("Vat", ignoreCase = true) -> listOf(
            "Caustic Soda (NaOH)" to 4.0,
            "Sodium Hydrosulphite" to 4.0,
            "Wetting Agent" to 1.0,
        )
        dyeClass.contains("Sulphur", ignoreCase = true) -> listOf(
            "Soda Ash" to 3.0,
            "Wetting Agent" to 1.0,
            "Salt" to 20.0,
        )
        else -> listOf(
            "Wetting Agent" to 1.0,
            "Salt" to 15.0,
        )
    }

    fun recommendedAfterTreatmentsForDyeClass(dyeClass: String): List<AfterTreatmentType> = when {
        dyeClass.contains("Disperse", ignoreCase = true) -> listOf(
            AfterTreatmentType.REDUCTION,
            AfterTreatmentType.NEUTRALIZATION
        )
        dyeClass.contains("Vat", ignoreCase = true) || dyeClass.contains("Sulphur", ignoreCase = true) -> listOf(
            AfterTreatmentType.OXIDATION,
            AfterTreatmentType.NEUTRALIZATION,
            AfterTreatmentType.SOAPING
        )
        dyeClass.contains("Reactive", ignoreCase = true) -> listOf(
            AfterTreatmentType.NEUTRALIZATION,
            AfterTreatmentType.SOAPING
        )
        dyeClass.contains("Acid", ignoreCase = true) || dyeClass.contains("Metal-Complex", ignoreCase = true) -> listOf(
            AfterTreatmentType.NEUTRALIZATION
        )
        else -> listOf(AfterTreatmentType.SOAPING)
    }
}
