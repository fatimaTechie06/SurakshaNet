package com.fatima.surakshanet01;

import java.util.Arrays;
import java.util.List;

public class MedicalGuide {

    public final String title;
    public final String emoji;
    public final String summary;
    public final List<String> steps;
    public final List<String> warnings;

    public MedicalGuide(String title, String emoji, String summary,
                        List<String> steps, List<String> warnings) {
        this.title    = title;
        this.emoji    = emoji;
        this.summary  = summary;
        this.steps    = steps;
        this.warnings = warnings;
    }

    // ── Preloaded guides ──────────────────────────────────────────────────

    public static List<MedicalGuide> getAllGuides() {
        return Arrays.asList(

                new MedicalGuide(
                        "Severe Bleeding",
                        "🩸",
                        "Control blood loss immediately. Act fast.",
                        Arrays.asList(
                                "Apply firm direct pressure with a clean cloth or bandage.",
                                "Do not remove the cloth — add more on top if soaked.",
                                "Elevate the injured limb above heart level if possible.",
                                "Apply a tourniquet 2 inches above wound if bleeding is life-threatening.",
                                "Tighten tourniquet until bleeding stops. Note the time applied.",
                                "Keep the person warm and still. Monitor for shock.",
                                "Seek emergency medical help immediately."
                        ),
                        Arrays.asList(
                                "Never remove an embedded object — stabilise it.",
                                "Do not apply tourniquet to neck, chest, or abdomen.",
                                "Tourniquet causes tissue damage — use only when life is at risk."
                        )
                ),

                new MedicalGuide(
                        "Burns",
                        "🔥",
                        "Cool the burn, protect the area, prevent infection.",
                        Arrays.asList(
                                "Remove the person from the heat source safely.",
                                "Cool the burn under cool (not cold) running water for 20 minutes.",
                                "Remove jewellery and clothing near the burn — not if stuck to skin.",
                                "Cover loosely with a clean non-fluffy bandage or cling film.",
                                "Give painkiller if available (paracetamol or ibuprofen).",
                                "Do not burst blisters — this risks infection.",
                                "For burns larger than palm or on face/hands/genitals — get medical help."
                        ),
                        Arrays.asList(
                                "Never use ice, butter, toothpaste, or oil on burns.",
                                "Never use fluffy cotton wool — fibres stick to the wound.",
                                "Chemical burns: brush off dry chemical first, then rinse 20+ min."
                        )
                ),

                new MedicalGuide(
                        "Fractures",
                        "🦴",
                        "Immobilise the injury. Do not try to realign bones.",
                        Arrays.asList(
                                "Tell the person not to move the injured area.",
                                "Support the injury in the position found using your hands.",
                                "Improvise a splint using a rigid object (stick, rolled newspaper).",
                                "Pad the splint with soft material before securing.",
                                "Tie the splint above and below the fracture — not over it.",
                                "Check circulation beyond the splint (fingers/toes should be warm).",
                                "Treat for shock: keep warm, lie down, raise legs if no spinal injury."
                        ),
                        Arrays.asList(
                                "Never try to straighten a broken bone.",
                                "Do not move person if spinal injury is suspected.",
                                "Open fractures (bone visible) — cover wound, do not push bone back."
                        )
                ),

                new MedicalGuide(
                        "Choking",
                        "😮",
                        "Clear the airway quickly — seconds matter.",
                        Arrays.asList(
                                "Ask: Are you choking? If they cannot speak, act immediately.",
                                "Give 5 firm back blows between shoulder blades with heel of hand.",
                                "Check mouth after each blow — remove any visible obstruction.",
                                "If ineffective: give 5 abdominal thrusts (Heimlich manoeuvre).",
                                "Stand behind, make fist above navel, pull sharply inward and upward.",
                                "Alternate 5 back blows and 5 abdominal thrusts.",
                                "If unconscious: start CPR and call emergency services."
                        ),
                        Arrays.asList(
                                "Never do blind finger sweeps in the mouth.",
                                "For infants under 1 year: use 5 back blows + 5 chest thrusts only.",
                                "After abdominal thrusts always get medical evaluation."
                        )
                ),

                new MedicalGuide(
                        "Shock",
                        "⚡",
                        "Maintain blood flow to vital organs.",
                        Arrays.asList(
                                "Lay the person flat on their back.",
                                "Raise legs 12 inches (30 cm) unless head, neck, spine or leg injured.",
                                "Do not give anything to eat or drink.",
                                "Keep them warm with a blanket — prevent heat loss.",
                                "Loosen tight clothing around neck and chest.",
                                "Monitor breathing and pulse every few minutes.",
                                "If they stop breathing, begin CPR."
                        ),
                        Arrays.asList(
                                "Do not raise legs if fracture, head, or spinal injury is suspected.",
                                "Do not leave the person alone.",
                                "Shock is life-threatening — always get emergency help."
                        )
                ),

                new MedicalGuide(
                        "CPR (Adult)",
                        "❤️",
                        "30 compressions then 2 rescue breaths. Keep going.",
                        Arrays.asList(
                                "Check scene is safe. Tap shoulders: Are you OK?",
                                "If unresponsive and not breathing normally — call for help.",
                                "Place heel of hand on centre of chest (lower half of breastbone).",
                                "Interlock fingers. Keep arms straight.",
                                "Press down 5–6 cm at 100–120 compressions per minute.",
                                "After 30 compressions: tilt head, lift chin, give 2 rescue breaths.",
                                "Each breath should make chest rise visibly.",
                                "Continue 30:2 cycle until help arrives or person recovers."
                        ),
                        Arrays.asList(
                                "Compression-only CPR is acceptable if unwilling to give breaths.",
                                "Do not stop for more than 10 seconds.",
                                "If AED is available, use it as soon as possible."
                        )
                ),

                new MedicalGuide(
                        "Hypothermia",
                        "🥶",
                        "Rewarm gently. Rapid rewarming causes cardiac arrest.",
                        Arrays.asList(
                                "Move person to warm, dry, sheltered area.",
                                "Remove wet clothing carefully.",
                                "Cover with blankets including head — leave face clear.",
                                "Use body heat if blankets unavailable.",
                                "Give warm (not hot) sweet drinks if fully conscious.",
                                "Place chemical heat packs wrapped in cloth to armpits/groin.",
                                "Keep horizontal — sudden movement can trigger cardiac arrest."
                        ),
                        Arrays.asList(
                                "Never give alcohol — it accelerates heat loss.",
                                "Never rub limbs — causes cold blood to rush to heart.",
                                "Never place in hot bath — rewarming shock can be fatal."
                        )
                ),

                new MedicalGuide(
                        "Wound Infection",
                        "🤕",
                        "Clean thoroughly. Watch for spreading infection signs.",
                        Arrays.asList(
                                "Wash hands thoroughly before touching the wound.",
                                "Rinse wound under clean running water for 5–10 minutes.",
                                "Gently clean around wound with soap — not inside it.",
                                "Pat dry with clean cloth. Apply antibiotic ointment if available.",
                                "Cover with sterile dressing. Change dressing daily.",
                                "Monitor for: increasing redness, warmth, swelling, pus, fever.",
                                "If red streaks appear from wound — seek help immediately (sepsis risk)."
                        ),
                        Arrays.asList(
                                "Never use hydrogen peroxide inside wounds — damages tissue.",
                                "Do not close deep or puncture wounds — traps bacteria.",
                                "Animal bites always need medical evaluation (rabies risk)."
                        )
                )
        );
    }
}
