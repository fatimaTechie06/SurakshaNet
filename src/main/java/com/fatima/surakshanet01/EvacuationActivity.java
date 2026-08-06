package com.fatima.surakshanet01;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class EvacuationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_evacuation);

        TextView tv = findViewById(R.id.tvEvacContent);
        tv.setText(getEvacuationContent());
    }

    private String getEvacuationContent() {
        return
                "GENERAL EVACUATION RULES\n"
                        + "━━━━━━━━━━━━━━━━━━━━━━━━\n\n"

                        + "BEFORE YOU LEAVE\n"
                        + "• Alert everyone nearby using the app SOS button.\n"
                        + "• Take water, food, first aid kit, phone, documents.\n"
                        + "• Wear sturdy shoes and weather-appropriate clothing.\n"
                        + "• Tell someone your evacuation route.\n"
                        + "• Disconnect electrical appliances. Turn off gas.\n\n"

                        + "CHOOSING A ROUTE\n"
                        + "━━━━━━━━━━━━━━━━\n"
                        + "• Always move away from the threat (fire, flood, conflict).\n"
                        + "• Prefer open ground over enclosed spaces.\n"
                        + "• Avoid bridges, underpasses, and flood-prone roads.\n"
                        + "• If roads are blocked: move on foot through open fields.\n"
                        + "• Mark your path for others following behind.\n\n"

                        + "SAFE ZONES TO SEEK\n"
                        + "━━━━━━━━━━━━━━━━━━\n"
                        + "• High ground (for floods and tsunamis).\n"
                        + "• Solid concrete buildings away from windows (for blasts).\n"
                        + "• Open areas away from trees and structures (for earthquakes).\n"
                        + "• Underground shelters (for aerial threats).\n\n"

                        + "GROUP MOVEMENT RULES\n"
                        + "━━━━━━━━━━━━━━━━━━━━\n"
                        + "• Designate one leader — everyone follows one decision.\n"
                        + "• Keep the group together — no one moves alone.\n"
                        + "• Injured persons: improvise stretcher, rotate carriers.\n"
                        + "• Rest every 45–60 minutes. Hydrate continuously.\n"
                        + "• Use app Mesh Chat to coordinate with other groups.\n\n"

                        + "SIGNALS FOR RESCUE\n"
                        + "━━━━━━━━━━━━━━━━━━\n"
                        + "• Use SOS button to alert mesh network.\n"
                        + "• Use Silent Signals for flashlight Morse signalling.\n"
                        + "• Place large X on ground with rocks/cloth if stranded.\n"
                        + "• Three fires in a triangle = international distress signal.\n\n"

                        + "IF YOU CANNOT EVACUATE\n"
                        + "━━━━━━━━━━━━━━━━━━━━━━\n"
                        + "• Shelter in the strongest part of the building.\n"
                        + "• Stay away from windows and exterior walls.\n"
                        + "• Signal your location from roof or window.\n"
                        + "• Conserve phone battery — use only for emergencies.\n"
                        + "• Stay connected via app mesh even without internet.\n";
    }
}
