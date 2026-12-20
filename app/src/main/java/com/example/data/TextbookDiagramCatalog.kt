package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TextbookDiagram(
    val id: String,
    val assetPath: String,
    val chapter: Int,
    val figureLabel: String,
    val titleEn: String,
    val titleGu: String,
    val keywords: List<String>,
) {
    val displayChapter: String get() = "Ch $chapter"
}

/**
 * Fully offline catalog of 44 cropped, background-cleaned diagrams from the
 * Std 10 Science textbook (Gujarati edition). Supports English, Gujarati,
 * phonetic transliterations, and typo/matra-tolerant fuzzy matching so writing
 * e.g. "Foodweb", "આહારજાળ", "અહરજાળ", or "aharjal" instantly matches.
 */
object TextbookDiagramCatalog {

    val allDiagrams: List<TextbookDiagram> = listOf(
        TextbookDiagram(
            id = "electrolysis_water",
            assetPath = "textbook_diagrams/electrolysis_water.png",
            chapter = 1,
            figureLabel = "1.6",
            titleEn = "Electrolysis of Water",
            titleGu = "પાણીનું વિદ્યુતવિભાજન",
            keywords = listOf(
                "electrolysis", "water electrolysis", "h2o", "hydrogen", "oxygen",
                "cathode", "anode", "પાણીનું વિદ્યુતવિભાજન", "વિદ્યુતવિભાજન", "vidyutvibhajan", "paninu",
                "paninu vidyutvibhajan", "વિઘટન",
            ),
        ),
        TextbookDiagram(
            id = "ph_scale",
            assetPath = "textbook_diagrams/ph_scale.png",
            chapter = 2,
            figureLabel = "2.7",
            titleEn = "pH Scale",
            titleGu = "pH માપક્રમ",
            keywords = listOf(
                "ph", "ph scale", "acid", "base", "neutral", "alkali", "acidic", "basic",
                "એસિડ", "બેઇઝ", "તટસ્થ", "pH માપક્રમ", "ph mapkram",
            ),
        ),
        TextbookDiagram(
            id = "chlor_alkali",
            assetPath = "textbook_diagrams/chlor_alkali.png",
            chapter = 2,
            figureLabel = "2.8",
            titleEn = "Chlor-Alkali Process",
            titleGu = "ક્લોર-આલ્કલી પ્રક્રિયા",
            keywords = listOf(
                "chlor alkali", "chlor-alkali", "brine", "naoh", "sodium hydroxide", "chlorine",
                "ક્લોર આલ્કલી", "ક્લોર-આલ્કલી", "કલોર આલ્કલી", "klor alkali",
            ),
        ),
        TextbookDiagram(
            id = "rusting_iron",
            assetPath = "textbook_diagrams/rusting_iron.png",
            chapter = 3,
            figureLabel = "3.13",
            titleEn = "Rusting of Iron Nails",
            titleGu = "લોખંડને કાટ લાગવો",
            keywords = listOf(
                "rust", "rusting", "corrosion", "iron nail", "iron", "kat", "lohand",
                "લોખંડને કાટ", "કાટ", "ક્ષારણ", "ksharan", "rusting test tube",
            ),
        ),
        TextbookDiagram(
            id = "micelle_soap",
            assetPath = "textbook_diagrams/micelle_soap.png",
            chapter = 4,
            figureLabel = "4.12",
            titleEn = "Soap Micelle Formation",
            titleGu = "મિસેલનું નિર્માણ",
            keywords = listOf(
                "micelle", "soap", "detergent", "cleaning action", "oil droplet",
                "મિસેલ", "સાબુ", "પ્રક્ષાલક", "misel", "sabu",
            ),
        ),
        TextbookDiagram(
            id = "periodic_table",
            assetPath = "textbook_diagrams/periodic_table.png",
            chapter = 5,
            figureLabel = "5.6",
            titleEn = "Modern Periodic Table",
            titleGu = "આધુનિક આવર્ત કોષ્ટક",
            keywords = listOf(
                "periodic table", "modern periodic table", "elements", "mendeleev", "avart koshtak",
                "આવર્ત કોષ્ટક", "આધુનિક આવર્ત કોષ્ટક", "તત્વો", "groups", "periods",
            ),
        ),
        TextbookDiagram(
            id = "leaf_ts",
            assetPath = "textbook_diagrams/leaf_ts.png",
            chapter = 6,
            figureLabel = "6.1",
            titleEn = "Cross Section of Leaf (T.S.)",
            titleGu = "પર્ણનો આડો છેદ (T.S.)",
            keywords = listOf(
                "leaf", "cross section of leaf", "ts of leaf", "chloroplast", "cuticle",
                "photosynthesis", "પર્ણ", "પર્ણનો આડો છેદ", "parna", "parnano aado chhed", "પ્રકાશસંશ્લેષણ",
            ),
        ),
        TextbookDiagram(
            id = "stomata",
            assetPath = "textbook_diagrams/stomata.png",
            chapter = 6,
            figureLabel = "6.3",
            titleEn = "Open & Closed Stomata",
            titleGu = "વાયુરંધ્ર (ખુલ્લું અને બંધ)",
            keywords = listOf(
                "stomata", "guard cell", "open stomata", "closed stomata", "pore",
                "વાયુરંધ્ર", "રક્ષક કોષ", "vayurandhra", "parnrandhra", "પર્ણરંધ્ર",
            ),
        ),
        TextbookDiagram(
            id = "amoeba_nutrition",
            assetPath = "textbook_diagrams/amoeba_nutrition.png",
            chapter = 6,
            figureLabel = "6.5",
            titleEn = "Nutrition in Amoeba",
            titleGu = "અમીબામાં પોષણ",
            keywords = listOf(
                "amoeba", "amiba", "nutrition in amoeba", "pseudopodia", "food vacuole",
                "અમીબા", "અમીબામાં પોષણ", "કૂટપાદ", "અન્નધાની", "amibama poshan",
            ),
        ),
        TextbookDiagram(
            id = "human_digestive",
            assetPath = "textbook_diagrams/human_digestive.png",
            chapter = 6,
            figureLabel = "6.6",
            titleEn = "Human Digestive System",
            titleGu = "મનુષ્યનું પાચનતંત્ર",
            keywords = listOf(
                "digestive system", "human digestive", "digestion", "stomach", "liver",
                "intestine", "pancreas", "પાચનતંત્ર", "મનુષ્યનું પાચનતંત્ર", "જઠર", "યકૃત",
                "આંતરડું", "pachantantra", "pachan",
            ),
        ),
        TextbookDiagram(
            id = "human_respiratory",
            assetPath = "textbook_diagrams/human_respiratory.png",
            chapter = 6,
            figureLabel = "6.9",
            titleEn = "Human Respiratory System",
            titleGu = "મનુષ્યનું શ્વસનતંત્ર",
            keywords = listOf(
                "respiratory system", "human respiratory", "lungs", "trachea", "alveoli",
                "breathing", "respiration", "શ્વસનતંત્ર", "ફેફસાં", "શ્વાસનળી", "વાયુકોષ્ઠ",
                "shvasantantra", "shwasantantra", "fefsa",
            ),
        ),
        TextbookDiagram(
            id = "human_heart",
            assetPath = "textbook_diagrams/human_heart.png",
            chapter = 6,
            figureLabel = "6.10",
            titleEn = "Human Heart",
            titleGu = "મનુષ્યનું હૃદય",
            keywords = listOf(
                "heart", "human heart", "aorta", "ventricle", "atrium", "cardiac",
                "હૃદય", "મનુષ્યનું હૃદય", "hriday", "hraday", "hruday", "ધમની", "શિરા",
            ),
        ),
        TextbookDiagram(
            id = "double_circulation",
            assetPath = "textbook_diagrams/double_circulation.png",
            chapter = 6,
            figureLabel = "6.11",
            titleEn = "Double Circulation of Blood",
            titleGu = "રુધિરનું બેવડું પરિવહન",
            keywords = listOf(
                "double circulation", "blood circulation", "oxygen transport", "circulation",
                "બેવડું પરિવહન", "રુધિર પરિવહન", "પરિવહન", "parivahan", "bevdum parivahan",
            ),
        ),
        TextbookDiagram(
            id = "human_excretory",
            assetPath = "textbook_diagrams/human_excretory.png",
            chapter = 6,
            figureLabel = "6.13",
            titleEn = "Human Excretory System",
            titleGu = "મનુષ્યનું ઉત્સર્જનતંત્ર",
            keywords = listOf(
                "excretory system", "excretion", "kidney", "ureter", "urinary bladder",
                "ઉત્સર્જનતંત્ર", "ઉત્સર્જન", "મૂત્રપિંડ", "મૂત્રાશય", "utsarjantantra", "utsarjan",
            ),
        ),
        TextbookDiagram(
            id = "nephron",
            assetPath = "textbook_diagrams/nephron.png",
            chapter = 6,
            figureLabel = "6.14",
            titleEn = "Structure of a Nephron",
            titleGu = "ઉત્સર્ગએકમ (નેફ્રોન)",
            keywords = listOf(
                "nephron", "bowman", "glomerulus", "tubule", "kidney unit",
                "નેફ્રોન", "ઉત્સર્ગએકમ", "બાઉમેનની કોથળી", "utsargekam",
            ),
        ),
        TextbookDiagram(
            id = "neuron",
            assetPath = "textbook_diagrams/neuron.png",
            chapter = 7,
            figureLabel = "7.1a",
            titleEn = "Structure of Neuron",
            titleGu = "ચેતાકોષની રચના",
            keywords = listOf(
                "neuron", "nerve cell", "axon", "dendrite", "cell body", "synapse",
                "ચેતાકોષ", "શિખાતંતુ", "અક્ષતંતુ", "chetakosh", "cheta kosh",
            ),
        ),
        TextbookDiagram(
            id = "neuromuscular_junction",
            assetPath = "textbook_diagrams/neuromuscular_junction.png",
            chapter = 7,
            figureLabel = "7.1b",
            titleEn = "Neuromuscular Junction",
            titleGu = "ચેતાસ્નાયુ સંધાન",
            keywords = listOf(
                "neuromuscular junction", "synapse", "muscle fiber", "nerve impulse",
                "ચેતાસ્નાયુ સંધાન", "ચેતોપાગમ", "sangan", "cheto pagam", "snayu sandhan",
            ),
        ),
        TextbookDiagram(
            id = "reflex_arc",
            assetPath = "textbook_diagrams/reflex_arc.png",
            chapter = 7,
            figureLabel = "7.2",
            titleEn = "Reflex Arc",
            titleGu = "પરાવર્તી કમાન",
            keywords = listOf(
                "reflex arc", "reflex", "spinal cord", "sensory neuron", "motor neuron",
                "પરાવર્તી કમાન", "પરાવર્તી ક્રિયા", "paravarti kaman", "karodrajju", "કરોડરજ્જુ",
            ),
        ),
        TextbookDiagram(
            id = "human_brain",
            assetPath = "textbook_diagrams/human_brain.png",
            chapter = 7,
            figureLabel = "7.3",
            titleEn = "Human Brain",
            titleGu = "મનુષ્યનું મગજ",
            keywords = listOf(
                "brain", "human brain", "cerebrum", "cerebellum", "medulla", "pons",
                "pituitary", "hypothalamus", "મગજ", "મનુષ્યનું મગજ", "અગ્રમગજ", "પશ્ચમગજ",
                "magaj", "anumasthishk",
            ),
        ),
        TextbookDiagram(
            id = "endocrine_glands",
            assetPath = "textbook_diagrams/endocrine_glands.png",
            chapter = 7,
            figureLabel = "7.7",
            titleEn = "Endocrine Glands (Male & Female)",
            titleGu = "અંતઃસ્ત્રાવી ગ્રંથિઓ",
            keywords = listOf(
                "endocrine", "endocrine glands", "hormone", "thyroid", "adrenal", "pancreas",
                "pituitary", "testes", "ovary", "અંતઃસ્ત્રાવી ગ્રંથિઓ", "ગ્રંથિ", "અંતઃસ્ત્રાવ",
                "antahstravi", "granthi",
            ),
        ),
        TextbookDiagram(
            id = "flower_ls",
            assetPath = "textbook_diagrams/flower_ls.png",
            chapter = 8,
            figureLabel = "8.7",
            titleEn = "Longitudinal Section of Flower",
            titleGu = "પુષ્પનો આયામ છેદ",
            keywords = listOf(
                "flower", "ls of flower", "stamen", "pistil", "petal", "sepal", "ovary", "anther",
                "પુષ્પ", "પુષ્પનો આયામ છેદ", "સ્ત્રીકેસર", "પુંકેસર", "pushpa", "phool", "ફૂલ",
            ),
        ),
        TextbookDiagram(
            id = "male_reproductive",
            assetPath = "textbook_diagrams/male_reproductive.png",
            chapter = 8,
            figureLabel = "8.10",
            titleEn = "Male Reproductive System",
            titleGu = "નર માનવ (પુરુષ) પ્રજનનતંત્ર",
            keywords = listOf(
                "male reproductive system", "male reproductive", "male reproduction",
                "human male", "testis", "prostate", "vas deferens", "sperm", "penis", "scrotum",
                "નર પ્રજનનતંત્ર", "પુરુષ પ્રજનનતંત્ર", "નર માનવ પ્રજનનતંત્ર", "શુક્રપિંડ", "શુક્રવાહિની",
                "nar prajanantantra", "nar prajanan", "purush prajanantantra", "male",
            ),
        ),
        TextbookDiagram(
            id = "female_reproductive",
            assetPath = "textbook_diagrams/female_reproductive.png",
            chapter = 8,
            figureLabel = "8.11",
            titleEn = "Female Reproductive System",
            titleGu = "માદા માનવ (સ્ત્રી) પ્રજનનતંત્ર",
            keywords = listOf(
                "female reproductive system", "female reproductive", "female reproduction",
                "human female", "ovary", "uterus", "oviduct", "fallopian", "cervix", "vagina",
                "માદા પ્રજનનતંત્ર", "સ્ત્રી પ્રજનનતંત્ર", "માદા માનવ પ્રજનનતંત્ર", "અંડપિંડ", "ગર્ભાશય",
                "mada prajanantantra", "mada prajanan", "stri prajanantantra", "female",
            ),
        ),
        TextbookDiagram(
            id = "sex_determination",
            assetPath = "textbook_diagrams/sex_determination.png",
            chapter = 9,
            figureLabel = "9.6",
            titleEn = "Sex Determination in Humans",
            titleGu = "માનવમાં લિંગ નિશ્ચયન",
            keywords = listOf(
                "sex determination", "chromosomes", "xx xy", "heredity", "gender",
                "લિંગ નિશ્ચયન", "રંગસૂત્ર", "ling nishchayan", "ling nirdharan",
            ),
        ),
        TextbookDiagram(
            id = "human_eye",
            assetPath = "textbook_diagrams/human_eye.png",
            chapter = 11,
            figureLabel = "11.1",
            titleEn = "The Human Eye",
            titleGu = "માનવ આંખ",
            keywords = listOf(
                "human eye", "eye", "retina", "cornea", "iris", "pupil", "optic nerve", "lens",
                "આંખ", "માનવ આંખ", "નેત્રપટલ", "aankh", "manav aankh", "ankh",
            ),
        ),
        TextbookDiagram(
            id = "myopia",
            assetPath = "textbook_diagrams/myopia.png",
            chapter = 11,
            figureLabel = "11.2",
            titleEn = "Myopia (Near-sightedness)",
            titleGu = "લઘુદ્રષ્ટિની ખામી (માયોપિયા)",
            keywords = listOf(
                "myopia", "near sightedness", "short sightedness", "concave lens",
                "લઘુદ્રષ્ટિ", "માયોપિયા", "laghudrashti", "najar khami",
            ),
        ),
        TextbookDiagram(
            id = "hypermetropia",
            assetPath = "textbook_diagrams/hypermetropia.png",
            chapter = 11,
            figureLabel = "11.3",
            titleEn = "Hypermetropia (Far-sightedness)",
            titleGu = "ગુરુદ્રષ્ટિની ખામી (હાઇપરમેટ્રોપિયા)",
            keywords = listOf(
                "hypermetropia", "far sightedness", "long sightedness", "convex lens",
                "ગુરુદ્રષ્ટિ", "હાઇપરમેટ્રોપિયા", "gurudrashti",
            ),
        ),
        TextbookDiagram(
            id = "prism_refraction",
            assetPath = "textbook_diagrams/prism_refraction.png",
            chapter = 11,
            figureLabel = "11.4",
            titleEn = "Refraction Through a Glass Prism",
            titleGu = "કાચના પ્રિઝમ વડે પ્રકાશનું વક્રીભવન",
            keywords = listOf(
                "prism", "glass prism", "refraction", "angle of deviation", "incident ray",
                "પ્રિઝમ", "વક્રીભવન", "prizm", "vakribhavan", "કાચનો પ્રિઝમ",
            ),
        ),
        TextbookDiagram(
            id = "dispersion_spectrum",
            assetPath = "textbook_diagrams/dispersion_spectrum.png",
            chapter = 11,
            figureLabel = "11.5",
            titleEn = "Dispersion of White Light",
            titleGu = "શ્વેત પ્રકાશનું વિભાજન (વર્ણપટ)",
            keywords = listOf(
                "dispersion", "spectrum", "vibgyor", "white light", "rainbow colors", "prism",
                "વિભાજન", "વર્ણપટ", "vibhajan", "varnapat", "શ્વેત પ્રકાશ", "જાનીવાલીપીનારા",
            ),
        ),
        TextbookDiagram(
            id = "ohms_law_circuit",
            assetPath = "textbook_diagrams/ohms_law_circuit.png",
            chapter = 12,
            figureLabel = "12.2",
            titleEn = "Ohm's Law Circuit Diagram",
            titleGu = "ઓહ્મના નિયમનો વિદ્યુત પરિપથ",
            keywords = listOf(
                "ohm", "ohms law", "ohm's law", "circuit", "voltmeter", "ammeter", "resistor",
                "ઓહ્મનો નિયમ", "ઓહ્મ", "વિદ્યુત પરિપથ", "paripath", "ohmano niyam",
            ),
        ),
        TextbookDiagram(
            id = "vi_graph",
            assetPath = "textbook_diagrams/vi_graph.png",
            chapter = 12,
            figureLabel = "12.3",
            titleEn = "V–I Graph (Ohm's Law)",
            titleGu = "V-I આલેખ (ઓહ્મનો નિયમ)",
            keywords = listOf(
                "v-i graph", "vi graph", "ohms law graph", "voltage current graph",
                "આલેખ", "v-i", "વિદ્યુતપ્રવાહ", "વિદ્યુતસ્થિતિમાન",
            ),
        ),
        TextbookDiagram(
            id = "resistors_series",
            assetPath = "textbook_diagrams/resistors_series.png",
            chapter = 12,
            figureLabel = "12.6",
            titleEn = "Resistors in Series",
            titleGu = "અવરોધોનું શ્રેણી જોડાણ",
            keywords = listOf(
                "series", "resistors in series", "series circuit", "resistance",
                "શ્રેણી જોડાણ", "અવરોધોનું શ્રેણી", "shreni jodan", "avrodh",
            ),
        ),
        TextbookDiagram(
            id = "resistors_parallel",
            assetPath = "textbook_diagrams/resistors_parallel.png",
            chapter = 12,
            figureLabel = "12.7",
            titleEn = "Resistors in Parallel",
            titleGu = "અવરોધોનું સમાંતર જોડાણ",
            keywords = listOf(
                "parallel", "resistors in parallel", "parallel circuit", "resistance",
                "સમાંતર જોડાણ", "અવરોધોનું સમાંતર", "samantar jodan",
            ),
        ),
        TextbookDiagram(
            id = "bar_magnet_compass",
            assetPath = "textbook_diagrams/bar_magnet_compass.png",
            chapter = 13,
            figureLabel = "13.3",
            titleEn = "Tracing Field Lines with Compass",
            titleGu = "હોકાયંત્ર વડે ચુંબકીય ક્ષેત્રરેખાઓ",
            keywords = listOf(
                "compass", "magnetic compass", "bar magnet experiment",
                "હોકાયંત્ર", "ચુંબક", "hokayantra", "chumbak",
            ),
        ),
        TextbookDiagram(
            id = "bar_magnet_field",
            assetPath = "textbook_diagrams/bar_magnet_field.png",
            chapter = 13,
            figureLabel = "13.4",
            titleEn = "Magnetic Field Lines of Bar Magnet",
            titleGu = "ગજિયા ચુંબકની ક્ષેત્રરેખાઓ",
            keywords = listOf(
                "magnetic field", "bar magnet", "field lines", "north south pole",
                "ચુંબકીય ક્ષેત્રરેખાઓ", "ચુંબકીય ક્ષેત્ર", "ગજિયો ચુંબક", "chumbakiya kshetra",
            ),
        ),
        TextbookDiagram(
            id = "solenoid_field",
            assetPath = "textbook_diagrams/solenoid_field.png",
            chapter = 13,
            figureLabel = "13.10",
            titleEn = "Magnetic Field of a Solenoid",
            titleGu = "સોલેનોઇડનું ચુંબકીય ક્ષેત્ર",
            keywords = listOf(
                "solenoid", "electromagnet", "coil", "magnetic field solenoid",
                "સોલેનોઇડ", "વિદ્યુતચુંબક", "solenoid",
            ),
        ),
        TextbookDiagram(
            id = "electric_motor",
            assetPath = "textbook_diagrams/electric_motor.png",
            chapter = 13,
            figureLabel = "13.15",
            titleEn = "Electric Motor",
            titleGu = "વિદ્યુત મોટર",
            keywords = listOf(
                "electric motor", "motor", "dc motor", "split ring", "armature", "commutator",
                "વિદ્યુત મોટર", "મોટર", "vidyut motor", "motor",
            ),
        ),
        TextbookDiagram(
            id = "electric_generator",
            assetPath = "textbook_diagrams/electric_generator.png",
            chapter = 13,
            figureLabel = "13.19",
            titleEn = "Electric Generator",
            titleGu = "વિદ્યુત જનરેટર",
            keywords = listOf(
                "electric generator", "generator", "ac generator", "dynamo", "slip ring",
                "વિદ્યુત જનરેટર", "જનરેટર", "vidyut generator", "janretar",
            ),
        ),
        TextbookDiagram(
            id = "domestic_circuit",
            assetPath = "textbook_diagrams/domestic_circuit.png",
            chapter = 13,
            figureLabel = "13.20",
            titleEn = "Domestic Electric Circuit",
            titleGu = "ઘરેલું વિદ્યુત પરિપથ",
            keywords = listOf(
                "domestic circuit", "house wiring", "fuse", "earth wire", "live wire", "neutral wire",
                "ઘરેલું વિદ્યુત પરિપથ", "ઘરેલું પરિપથ", "ફ્યુઝ", "gharelu paripath", "fuse",
            ),
        ),
        TextbookDiagram(
            id = "food_chain",
            assetPath = "textbook_diagrams/food_chain.png",
            chapter = 15,
            figureLabel = "15.1",
            titleEn = "Food Chain",
            titleGu = "આહારશૃંખલા",
            keywords = listOf(
                "food chain", "foodchain", "aharshrankhla", "ahar shrinkhla", "aharshrukla",
                "આહારશૃંખલા", "અહરશૃંખલા", "આહાર શૃંખલા", "ecosystem", "નિયુસનતંત્ર", "નિવસનતંત્ર",
            ),
        ),
        TextbookDiagram(
            id = "trophic_levels",
            assetPath = "textbook_diagrams/trophic_levels.png",
            chapter = 15,
            figureLabel = "15.2",
            titleEn = "Trophic Levels Pyramid",
            titleGu = "પોષકસ્તરો",
            keywords = listOf(
                "trophic level", "trophic levels", "pyramid", "producers", "consumers",
                "પોષકસ્તરો", "પોષકસ્તર", "ઉત્પાદકો", "ઉપભોગી", "poshakstaro",
            ),
        ),
        TextbookDiagram(
            id = "food_web",
            assetPath = "textbook_diagrams/food_web.png",
            chapter = 15,
            figureLabel = "15.3",
            titleEn = "Food Web",
            titleGu = "આહારજાળ",
            keywords = listOf(
                "food web", "foodweb", "web", "ecosystem", "aharjal", "ahar jal", "aaharjal",
                "aahar jal", "આહારજાળ", "અહરજાળ", "આહાર જાળ", "અહારજાળ", "જાળ", "આહાર",
            ),
        ),
        TextbookDiagram(
            id = "energy_flow",
            assetPath = "textbook_diagrams/energy_flow.png",
            chapter = 15,
            figureLabel = "15.4",
            titleEn = "Flow of Energy in Ecosystem",
            titleGu = "ઊર્જાનો પ્રવાહ",
            keywords = listOf(
                "energy flow", "flow of energy", "10% law", "ten percent", "sunlight", "producers",
                "ઊર્જાનો પ્રવાહ", "ઉર્જાનો પ્રવાહ", "urjano pravah", "ऊर्जा", "ઉર્જા પ્રવાહ",
            ),
        ),
        TextbookDiagram(
            id = "khadin_harvesting",
            assetPath = "textbook_diagrams/khadin_harvesting.png",
            chapter = 16,
            figureLabel = "16.4",
            titleEn = "Khadin Water Harvesting",
            titleGu = "ખાદીન (પાણી સંગ્રહણ પદ્ધતિ)",
            keywords = listOf(
                "khadin", "water harvesting", "rainwater", "conservation",
                "ખાદીન", "પાણી સંગ્રહ", "જળ સંગ્રહ", "khadin", "pani sangrah",
            ),
        ),
    )

    val chapters: List<Int> by lazy { allDiagrams.map { it.chapter }.distinct().sorted() }

    /**
     * Normalizes English & Gujarati text so common spelling mistakes and missing vowel signs
     * (matras) like "અહરજાળ" vs "આહારજાળ" or "foodweb" vs "food web" match accurately.
     */
    fun normalize(input: String): String {
        val lower = input.lowercase().trim()
        val sb = StringBuilder(lower.length)
        for (ch in lower) {
            when (ch) {
                // Skip punctuation, zero-width joiners, and whitespace
                '-', '_', '.', ',', '/', '\\', '(', ')', ':', ';', '\'', '"', '?', '!',
                ' ', '\t', '\n', '\r', '\u200C', '\u200D', -> Unit
                // Fold Gujarati vowel signs/variants for typo-tolerant classroom matching
                '\u0ABE', '\u0AC0', '\u0ABF', '\u0AC1', '\u0AC2', '\u0AC7', '\u0AC8',
                '\u0ACB', '\u0ACC', '\u0A82', '\u0A83', '\u0ACD', -> Unit
                // Fold independent long vowels to short bases
                '\u0A86' -> sb.append('\u0A85') // આ -> અ
                '\u0A88' -> sb.append('\u0A87') // ઈ -> ઇ
                '\u0A8A' -> sb.append('\u0A89') // ઊ -> ઉ
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Full search used by the offline Textbook Diagram Search Bar.
     */
    fun search(query: String, chapterFilter: Int? = null): List<TextbookDiagram> {
        val pool = if (chapterFilter == null) allDiagrams else allDiagrams.filter { it.chapter == chapterFilter }
        val qRaw = query.trim().lowercase()
        if (qRaw.isEmpty()) return pool
        val qNorm = normalize(qRaw)
        if (qNorm.length < 2) return pool.filter { d ->
            d.titleEn.lowercase().contains(qRaw) || d.titleGu.contains(qRaw)
        }

        return pool.mapNotNull { diagram ->
            val score = scoreDiagram(diagram, qRaw, qNorm)
            if (score > 0) diagram to score else null
        }.sortedByDescending { it.second }.map { it.first }
    }

    private val suggestionStopWords = setOf(
        "human", "draw", "the", "and", "for", "with", "from", "this", "that", "what",
        "today", "learn", "explain", "show", "about", "diagram", "figure", "picture",
        "science", "class", "std", "system", "model", "structure", "process", "law",
        "વિશે", "સમજાવો", "દોરો", "આકૃતિ", "મનુષ્ય", "માનવ",
    )

    /**
     * Auto-suggestion trigger while teaching: returns up to 3 high-confidence matches
     * whenever text written/typed on the board mentions a textbook diagram concept.
     */
    fun suggestForText(text: String, limit: Int = 3): List<TextbookDiagram> {
        val trimmed = text.trim()
        if (trimmed.length < 3) return emptyList()
        val lower = trimmed.lowercase()
        val norm = normalize(trimmed)

        val tokens = lower.split(Regex("""[\s,.;:!?/()\-]+"""))
            .filter { it.length >= 3 && it !in suggestionStopWords }

        val scored = mutableMapOf<String, Pair<TextbookDiagram, Int>>()
        for (d in allDiagrams) {
            var best = scoreDiagram(d, lower, norm)
            for (tok in tokens) {
                val tokNorm = normalize(tok)
                if (tokNorm.length < 3 || tokNorm in suggestionStopWords) continue
                val s = scoreDiagram(d, tok, tokNorm)
                if (s > best) best = s
            }
            if (best >= 65) {
                scored[d.id] = d to best
            }
        }
        return scored.values
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun scoreDiagram(d: TextbookDiagram, qRaw: String, qNorm: String): Int {
        var best = 0
        val titleEnLower = d.titleEn.lowercase()
        val titleEnNorm = normalize(d.titleEn)
        val titleGuNorm = normalize(d.titleGu)

        if (titleEnLower == qRaw || d.titleGu == qRaw) return 120
        if (titleEnNorm == qNorm || titleGuNorm == qNorm) return 115
        if (qNorm.length >= 6 && titleEnNorm.length >= 6 && qNorm.contains(titleEnNorm)) best = max(best, 114)
        if (qNorm.length >= 4 && titleGuNorm.length >= 4 && qNorm.contains(titleGuNorm)) best = max(best, 112)
        if (titleEnLower.contains(qRaw) || d.titleGu.contains(qRaw)) best = max(best, 95)
        if (titleEnNorm.contains(qNorm) || titleGuNorm.contains(qNorm)) best = max(best, 90)
        if (d.figureLabel == qRaw) best = max(best, 100)

        for (kw in d.keywords) {
            val kwLower = kw.lowercase()
            val kwNorm = normalize(kw)
            if (kwNorm.isEmpty()) continue
            when {
                kwLower == qRaw || kwNorm == qNorm -> return 112
                kwNorm.length >= 4 && qNorm.contains(kwNorm) -> best = max(best, 88)
                qNorm.length >= 4 && kwNorm.contains(qNorm) -> best = max(best, 72)
                kwLower.contains(qRaw) -> best = max(best, 75)
                qNorm.length >= 5 && abs(kwNorm.length - qNorm.length) <= 2 -> {
                    val dist = levenshtein(qNorm, kwNorm)
                    if (dist == 1) best = max(best, 78)
                    else if (dist == 2 && qNorm.length >= 7) best = max(best, 60)
                }
            }
        }
        return best
    }

    private fun levenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        var prev = IntArray(n + 1) { it }
        var cur = IntArray(n + 1)
        for (i in 1..m) {
            cur[0] = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev; prev = cur; cur = tmp
        }
        return prev[n]
    }

    /**
     * Loads a tiny preview thumbnail bitmap directly from bundled assets (preserves PNG alpha).
     */
    fun loadAssetBitmap(context: Context, assetPath: String, maxSize: Int = 360): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }

    /**
     * Copies a bundled transparent PNG diagram into cacheDir/board_images so it works with
     * BoardPageData persistence, thumbnail loading, export, and dragging cleanly offline.
     */
    fun materializeDiagramToCache(
        context: Context,
        diagram: TextbookDiagram,
    ): Pair<String, Pair<Float, Float>>? {
        return runCatching {
            val dir = File(context.cacheDir, "board_images").apply { mkdirs() }
            val outFile = File(dir, "tb_${diagram.id}.png")
            if (!outFile.exists()) {
                context.assets.open(diagram.assetPath).use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(outFile.absolutePath, bounds)
            val w = max(bounds.outWidth.toFloat(), 1f)
            val h = max(bounds.outHeight.toFloat(), 1f)
            val ratio = h / w
            // Nice readable board diagram size in world pixels
            val displayW = 340f
            val displayH = (displayW * ratio).coerceIn(140f, 440f)
            outFile.absolutePath to (displayW to displayH)
        }.getOrNull()
    }
}
