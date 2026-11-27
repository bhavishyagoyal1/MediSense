package com.medisense.service;

import com.medisense.model.AssessmentGuidance;
import com.medisense.model.TriageLevel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GuidanceService {

    public List<AssessmentGuidance> generateGuidance(TriageLevel triageLevel, List<String> symptoms) {
        List<AssessmentGuidance> guidanceList = new ArrayList<>();
        int order = 1;

        if (triageLevel == TriageLevel.EMERGENCY) {
            guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                    "Seek immediate emergency medical care: dial 112 / 911 or proceed to the nearest emergency department immediately.", order++));
            guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                    "Do not drive yourself if you are feeling breathless, faint, or experiencing chest discomfort; arrange emergency ambulance transport.", order++));
            guidanceList.add(new AssessmentGuidance(null, "WHAT_YOU_CAN_DO",
                    "Rest in a comfortable, upright seated position to ease airway strain while emergency help is on the way.", order++));
            guidanceList.add(new AssessmentGuidance(null, "WHAT_YOU_CAN_DO",
                    "Keep any current medication bottles and emergency contact information accessible for attending paramedics.", order++));
            return guidanceList;
        }

        // What You Can Do
        guidanceList.add(new AssessmentGuidance(null, "WHAT_YOU_CAN_DO",
                "Rest adequately and ensure regular hydration with water, warm broths, or oral rehydration solutions.", order++));
        guidanceList.add(new AssessmentGuidance(null, "WHAT_YOU_CAN_DO",
                "Monitor your body temperature at morning and evening intervals to detect sudden fluctuations.", order++));
        guidanceList.add(new AssessmentGuidance(null, "WHAT_YOU_CAN_DO",
                "Avoid strenuous physical exertion and allow for quiet recuperation away from stressful activities.", order++));
        guidanceList.add(new AssessmentGuidance(null, "WHAT_YOU_CAN_DO",
                "Maintain continuous fluid intake of 2.0–2.5 L daily if tolerated, adjusting for personal health guidelines.", order++));

        // When to Seek Care
        if (triageLevel == TriageLevel.HIGH_URGENT) {
            guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                    "Schedule an in-person clinical consultation within 24 hours given your reported severity.", order++));
        }

        guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                "Symptoms become significantly worse or body temperature exceeds 103°F (39.4°C).", order++));
        guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                "New concerning symptoms appear, such as shortness of breath, persistent chest discomfort, or severe stiff neck.", order++));
        guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                "Symptoms persist beyond 5–7 days or interfere with normal fluid intake and retention.", order++));
        guidanceList.add(new AssessmentGuidance(null, "WHEN_TO_SEEK_CARE",
                "If severe breathing difficulty, sudden confusion, or fainting occurs, contact local emergency services immediately.", order++));

        return guidanceList;
    }
}
