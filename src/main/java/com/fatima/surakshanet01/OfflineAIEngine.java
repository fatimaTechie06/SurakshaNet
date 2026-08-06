package com.fatima.surakshanet01;

import java.util.*;

/**
 * Rule-based offline AI for survival queries.
 * No internet required. Pattern-matched responses.
 */
public class OfflineAIEngine {

    private static OfflineAIEngine instance;

    public static OfflineAIEngine getInstance() {
        if (instance == null) instance = new OfflineAIEngine();
        return instance;
    }

    private final List<Rule> rules = new ArrayList<>();

    private OfflineAIEngine() {
        buildRules();
    }

    // ── Query ─────────────────────────────────────────────────────────────

    public String query(String input) {
        if (input == null || input.trim().isEmpty())
            return "Please ask a question.";

        String lower = input.toLowerCase().trim();

        for (Rule rule : rules) {
            for (String keyword : rule.keywords) {
                if (lower.contains(keyword)) {
                    return rule.response;
                }
            }
        }

        return "I don't have specific information on that. "
                + "In an emergency: stay calm, assess your situation, "
                + "secure shelter and water first, then signal for help. "
                + "Check the Medical Guide for first aid questions.";
    }

    // ── Rules ─────────────────────────────────────────────────────────────

    private void buildRules() {

        // Water
        add(new String[]{"water", "drink", "dehydrat", "thirst"},
                "WATER SURVIVAL:\n\n"
                        + "• You can survive ~3 days without water.\n"
                        + "• Collect rainwater in any clean container.\n"
                        + "• Running water from streams is safer than still ponds.\n"
                        + "• Boil water for 1 full minute to kill pathogens (3 min at altitude).\n"
                        + "• Dig near dry riverbeds — water often sits just below surface.\n"
                        + "• Morning dew on leaves can be collected with a cloth.\n"
                        + "• Avoid seawater and urine — they worsen dehydration."
        );

        // Food
        add(new String[]{"food", "eat", "hunger", "starv", "forage"},
                "FOOD SURVIVAL:\n\n"
                        + "• You can survive ~3 weeks without food.\n"
                        + "• Prioritise water over food always.\n"
                        + "• Universal edibility test: rub on skin → wait 15 min → touch to lip → wait → eat tiny amount → wait 8 hours.\n"
                        + "• Avoid brightly coloured berries, bitter taste, or milky sap.\n"
                        + "• Insects (ants, grasshoppers, grubs) are high in protein — remove wings/legs.\n"
                        + "• Cook all meat to avoid parasites.\n"
                        + "• Cattail plants near water are fully edible."
        );

        // Shelter
        add(new String[]{"shelter", "camp", "sleep", "cold", "rain", "protect"},
                "SHELTER BUILDING:\n\n"
                        + "• Shelter is your #1 priority in cold or wet conditions.\n"
                        + "• Choose location away from flood paths, dead trees, and hilltops.\n"
                        + "• Lean-to: prop long branch against tree, lay branches diagonally, cover with leaves.\n"
                        + "• Debris hut: pile leaves 3 feet deep over a frame — excellent insulation.\n"
                        + "• Insulate from ground first — more heat is lost downward than upward.\n"
                        + "• Always keep shelter small — your body heats the space.\n"
                        + "• Mark your shelter with bright cloth for rescuers."
        );

        // Fire
        add(new String[]{"fire", "warm", "light", "ignit", "burn"},
                "STARTING A FIRE:\n\n"
                        + "• You need: tinder (dry leaves/bark dust), kindling (twigs), fuel (branches).\n"
                        + "• Build tinder bundle into a bird-nest shape.\n"
                        + "• Friction method (bow drill): create an ember in a notch, transfer to tinder.\n"
                        + "• Flint + steel: strike at 30° angle onto char cloth or tinder fungus.\n"
                        + "• Magnifying glass: focus sunlight onto dark tinder (works only in bright sun).\n"
                        + "• Keep fire small and controlled.\n"
                        + "• Signal fire: add green leaves for white smoke, rubber/plastic for black smoke."
        );

        // Signalling
        add(new String[]{"signal", "rescue", "help", "found", "sos", "lost"},
                "SIGNALLING FOR RESCUE:\n\n"
                        + "• Rule of 3: three of anything = distress signal (3 fires, 3 whistle blasts, 3 shots).\n"
                        + "• Signal mirror: reflect sunlight toward aircraft — visible up to 16 km.\n"
                        + "• Ground-to-air signals: X = need medical help, V = need help, → = moving this way.\n"
                        + "• Make signals at least 10 metres large in open ground.\n"
                        + "• Whistle carries further than shouting — use short blasts of 3.\n"
                        + "• Stay in one place if rescue is expected — easier to find you.\n"
                        + "• Use this app's SOS button to alert nearby mesh devices."
        );

        // Navigation
        add(new String[]{"navigat", "direction", "north", "compass", "lost", "map"},
                "NAVIGATION WITHOUT COMPASS:\n\n"
                        + "• Sun rises in east, sets in west. At noon (solar) it is due south (north hemisphere).\n"
                        + "• Stick shadow method: mark shadow tip, wait 15 min, mark again — line points east-west.\n"
                        + "• Night: find Polaris (North Star) — locate Big Dipper, follow the pointer stars.\n"
                        + "• Moss grows on north-facing (shadier) side of trees in northern hemisphere.\n"
                        + "• Follow water downstream — leads to civilisation.\n"
                        + "• Travel during daylight only — mark your path as you go.\n"
                        + "• If unsure — STOP. Stay Put Think Observe Plan."
        );

        // First aid
        add(new String[]{"bleed", "wound", "cut", "injur"},
                "Use the Medical Guide in the app for detailed step-by-step first aid.\n\n"
                        + "IMMEDIATE BLEEDING CONTROL:\n"
                        + "• Apply firm direct pressure — do not release.\n"
                        + "• Elevate the limb above heart level.\n"
                        + "• If blood soaks through, add more material on top — do not remove.\n"
                        + "• Life-threatening limb bleed: apply tourniquet 2 inches above wound."
        );

        // Earthquake
        add(new String[]{"earthquake", "quake", "tremor", "shaking"},
                "EARTHQUAKE RESPONSE:\n\n"
                        + "DURING:\n"
                        + "• Drop, Cover, Hold On — under a sturdy table or against interior wall.\n"
                        + "• Stay away from windows, exterior walls, and heavy furniture.\n"
                        + "• If outdoors: move to open area away from buildings and power lines.\n\n"
                        + "AFTER:\n"
                        + "• Expect aftershocks.\n"
                        + "• Check for gas leaks — do not use lighters or switches if you smell gas.\n"
                        + "• Do not use elevators.\n"
                        + "• If trapped: tap on pipe or wall. Shout only as last resort (conserves air)."
        );

        // Flood
        add(new String[]{"flood", "water rising", "flash flood"},
                "FLOOD SURVIVAL:\n\n"
                        + "• Move to high ground immediately — do not wait.\n"
                        + "• Never walk through moving water — 6 inches can knock you down.\n"
                        + "• Never drive through flooded roads — 2 feet of water moves a car.\n"
                        + "• If trapped in a vehicle: exit immediately if water is rising.\n"
                        + "• Turn off utilities at main switches if safe to do so.\n"
                        + "• Avoid contact with floodwater — it is likely contaminated.\n"
                        + "• Signal from roof — use bright cloth and the app SOS button."
        );

        // Bleeding/cardiac
        add(new String[]{"heart attack", "chest pain", "cardiac"},
                "HEART ATTACK SIGNS & RESPONSE:\n\n"
                        + "Signs: chest pressure/pain, pain in left arm/jaw, shortness of breath, sweating.\n\n"
                        + "• Keep person calm and still — sitting up is often most comfortable.\n"
                        + "• Loosen tight clothing around neck and chest.\n"
                        + "• Give aspirin 300mg if available and not allergic (chew, do not swallow whole).\n"
                        + "• If they lose consciousness and stop breathing — begin CPR immediately.\n"
                        + "• Use the app SOS to alert peers and seek help urgently."
        );

        // Snake bite
        add(new String[]{"snake", "bite", "venom", "poison"},
                "SNAKE BITE RESPONSE:\n\n"
                        + "• Keep the person calm and still — movement spreads venom faster.\n"
                        + "• Immobilise the bitten limb at or below heart level.\n"
                        + "• Remove watches, rings, tight clothing near the bite.\n"
                        + "• Mark the edge of swelling with pen and note the time.\n"
                        + "• Get to medical help as fast as possible — antivenom is the only treatment.\n\n"
                        + "NEVER:\n"
                        + "• Cut and suck the wound.\n"
                        + "• Apply tourniquet or ice.\n"
                        + "• Give alcohol or pain medications that thin blood."
        );

        // Mental health
        add(new String[]{"stress", "panic", "anxiety", "fear", "calm"},
                "STAYING CALM UNDER STRESS:\n\n"
                        + "• Box breathing: inhale 4 sec → hold 4 sec → exhale 4 sec → hold 4 sec. Repeat.\n"
                        + "• Ground yourself: name 5 things you can see, 4 you can touch, 3 you can hear.\n"
                        + "• Break the situation into small immediate tasks — focus only on the next step.\n"
                        + "• Talk to others if possible — social connection reduces panic.\n"
                        + "• Remember: your body's stress response is helping you survive.\n"
                        + "• Rest when possible — even 20 minutes improves decision-making significantly."
        );
    }

    private void add(String[] keywords, String response) {
        rules.add(new Rule(keywords, response));
    }

    private static class Rule {
        final String[] keywords;
        final String   response;
        Rule(String[] keywords, String response) {
            this.keywords = keywords;
            this.response = response;
        }
    }
}
