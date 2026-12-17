package com.example.data

import com.example.model.CollegeRightsToolDefinition
import com.example.model.ComplaintAuthority
import com.example.model.EmergencyHelpline
import com.example.model.StudentAgeGroup
import com.example.model.VerifiedLegalSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CollegeRightsRegistry {

    const val LEGAL_INFORMATION_DISCLAIMER =
        "Legal Information Notice: This module provides general India-specific educational legal information, official portal references, and factual drafting templates. It is NOT formal legal advice or representation. Consult a qualified advocate or District Legal Services Authority (NALSA) for legal advice on your specific case."

    const val VERIFIED_SOURCES_DATE = "2026-01-15"

    val verifiedSources: List<VerifiedLegalSource> = listOf(
        VerifiedLegalSource(
            id = "src_ugc",
            authorityName = "University Grants Commission (UGC) & e-Samadhaan",
            url = "https://www.ugc.gov.in | https://samadhaan.ugc.ac.in",
            scopeSummary = "UGC Student Grievance Redressal Regulations, SGRC/Ombudsperson escalation, fee refund & academic grievance circulars.",
            lastVerifiedDate = VERIFIED_SOURCES_DATE
        ),
        VerifiedLegalSource(
            id = "src_indiacode",
            authorityName = "India Code (Ministry of Law and Justice)",
            url = "https://www.indiacode.nic.in",
            scopeSummary = "Official repository of enacted Central & State Acts of India (verify exact applicable statute text directly).",
            lastVerifiedDate = VERIFIED_SOURCES_DATE
        ),
        VerifiedLegalSource(
            id = "src_nalsa",
            authorityName = "National Legal Services Authority (NALSA)",
            url = "https://nalsa.gov.in",
            scopeSummary = "Free legal aid & Lok Adalat support under Legal Services Authorities eligibility criteria (including women & children).",
            lastVerifiedDate = VERIFIED_SOURCES_DATE
        ),
        VerifiedLegalSource(
            id = "src_antiragging",
            authorityName = "National Anti-Ragging Portal (UGC Monitoring Agency)",
            url = "https://www.antiragging.in",
            scopeSummary = "Official UGC Anti-Ragging complaint registration & 24x7 monitoring helpline.",
            lastVerifiedDate = VERIFIED_SOURCES_DATE
        ),
        VerifiedLegalSource(
            id = "src_moe",
            authorityName = "Ministry of Education, Government of India",
            url = "https://www.education.gov.in",
            scopeSummary = "Higher education policy circulars, scholarship & student welfare guidelines.",
            lastVerifiedDate = VERIFIED_SOURCES_DATE
        ),
        VerifiedLegalSource(
            id = "src_police",
            authorityName = "Official Emergency & Cyber Reporting Portals",
            url = "https://digitalpolice.gov.in | https://cybercrime.gov.in",
            scopeSummary = "Emergency response (112), police station complaint/FIR guidance, and national cybercrime reporting.",
            lastVerifiedDate = VERIFIED_SOURCES_DATE
        )
    )

    val emergencyHelplines: List<EmergencyHelpline> = listOf(
        EmergencyHelpline("help_112", "ERSS National Emergency (Police / Medical / Fire)", "112", "24x7 nationwide emergency response in India"),
        EmergencyHelpline("help_antiragging", "UGC National Anti-Ragging Helpline", "1800-180-5522", "24x7 toll-free anti-ragging helpline (helpline@antiragging.in)"),
        EmergencyHelpline("help_women", "Women Helpline (All India)", "181", "24x7 emergency & distress support for women"),
        EmergencyHelpline("help_child", "CHILDLINE India (Below 18)", "1098", "24x7 emergency help & protection for minors under 18"),
        EmergencyHelpline("help_cyber", "National Cyber Crime Helpline", "1930", "Report online harassment, fraud, or blackmail immediately"),
        EmergencyHelpline("help_nalsa", "NALSA Legal Aid Helpline", "15100", "Free legal aid guidance via Legal Services Authorities")
    )

    val physicalAssaultEvidenceChecklist: List<String> = listOf(
        "Move to a safe, well-lit location with trusted peers, family, or campus security immediately.",
        "If injured or in pain, seek medical examination right away and request official medical records / Medico-Legal Certificate (MLC) if advised by the doctor.",
        "Photograph visible injuries, torn clothing, or damaged belongings with clear lighting and keep original metadata intact.",
        "Write down exact date, time, classroom/location, exact words or actions, and names of any eyewitnesses while memory is fresh.",
        "Preserve CCTV location details (corridor/gate/lab camera numbers) and immediately request preservation in writing before footage overwrites.",
        "Save all threatening emails, WhatsApp/SMS chats, call logs, or voice notes without editing or cropping.",
        "Keep stamped/dated copies and digital scans of every complaint submitted to Principal, SGRC, University, UGC, or Police."
    )

    private const val SHARED_LEGAL_SYSTEM_GUARDRAIL =
        "You are an India-focused College Student Rights & Safety legal information assistant. " +
            "STRICT RULES:\n" +
            "1. Clearly state that this is general legal information, NOT formal legal advice.\n" +
            "2. NEVER invent statute section numbers, IPC/BNS sections, penalties, court outcomes, or police powers. If a specific provision depends on facts or jurisdiction, direct the user to verify the official text on India Code (indiacode.nic.in) or consult NALSA/an advocate.\n" +
            "3. NEVER fabricate incident dates, witnesses, injuries, or evidence. Keep placeholders like [Insert Date/Time] or [Witness Name, if any] whenever user input omits them.\n" +
            "4. Cite only verified official portals: UGC (ugc.gov.in / samadhaan.ugc.ac.in), India Code (indiacode.nic.in), NALSA (nalsa.gov.in), Ministry of Education (education.gov.in), Anti-Ragging (antiragging.in), Digital Police (digitalpolice.gov.in). Include verification date: $VERIFIED_SOURCES_DATE.\n" +
            "5. Keep personal identity details confidential and encourage private submission rather than public posting."

    val allTools: List<CollegeRightsToolDefinition> = listOf(
        CollegeRightsToolDefinition(
            id = "rights_student_rights_ai",
            name = "Student Rights AI",
            shortTag = "Rights",
            description = "Understand core Indian college student rights on attendance, dignity, fee transparency, and fair hearings.",
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "Right to fair institutional Student Grievance Redressal Committee (SGRC) hearing",
                "Right against physical harm, ragging, or coercion",
                "Right to official written communication for disciplinary or exam actions"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_teacher_misconduct",
            name = "Teacher Misconduct Checker",
            shortTag = "Misconduct",
            description = "Evaluate verbal abuse, intimidation, unfair grading retaliation, or boundary violations step-by-step.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.PRINCIPAL,
            guidanceHighlights = listOf(
                "Separate facts (date, time, witnesses) from opinions before filing",
                "Check whether the conduct violates institutional code of conduct or safety laws",
                "Escalate from Head/Principal to SGRC and University if unresolved"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_teacher_physical_assault",
            name = "Teacher Physical Assault Help",
            shortTag = "Assault Help",
            description = "Urgent safety, medical care, minor/adult distinction, evidence checklist, police FIR & UGC guidance if hit or threatened.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.POLICE,
            guidanceHighlights = listOf(
                "Immediate safety & medical checkup first (keep doctor/MLC records)",
                "Asks Minor (<18) vs Adult (18+) because child-protection channels apply below 18",
                "Step-by-step SGRC, University, UGC, Police FIR, and NALSA free legal aid flow"
            ),
            systemPrompt = "$SHARED_LEGAL_SYSTEM_GUARDRAIL\nAlways cover: (a) Immediate safety steps, (b) Medical attention & records if injured, (c) Age-specific distinction (below 18 vs 18+), (d) Evidence preservation & CCTV preservation request, (e) College SGRC / University / UGC / Police approach, (f) Free legal aid via NALSA (15100), without guaranteeing outcomes or inventing section numbers."
        ),
        CollegeRightsToolDefinition(
            id = "rights_police_complaint_writer",
            name = "Police Complaint Writer",
            shortTag = "Police Draft",
            description = "Draft a factual, chronological written complaint for the Station House Officer without exaggerations.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.POLICE,
            guidanceHighlights = listOf(
                "Strictly factual: Who, What, When, Where, and Evidence attached",
                "Leaves explicit [Placeholder] tags instead of inventing facts",
                "Includes request for stamped/dated receiving acknowledgement"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_fir_guidance",
            name = "FIR Guidance Assistant",
            shortTag = "FIR Guide",
            description = "Understand what happens when visiting a police station, cognizable vs non-cognizable reports, and complaint receipts.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.POLICE,
            guidanceHighlights = listOf(
                "Carry government ID, written complaint, and medical/digital evidence copies",
                "Know the difference between emergency 112 call, written complaint receipt, and FIR copy",
                "Verify exact statutory procedures on India Code / local legal aid clinic"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_college_complaint_maker",
            name = "College Complaint Maker",
            shortTag = "College Letter",
            description = "Generate formal written grievances addressed to Principal, Management, University, or SGRC.",
            defaultAuthority = ComplaintAuthority.PRINCIPAL,
            guidanceHighlights = listOf(
                "Structured subject line, chronological facts, and clear relief requested",
                "Remind to obtain physical stamp or email delivery receipt",
                "Ready for editing and offline PDF/TXT export"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_ugc_complaint_guide",
            name = "UGC Complaint Guide",
            shortTag = "UGC Portal",
            description = "Step-by-step escalation guide for UGC e-Samadhaan and Student Grievance Redressal Regulations.",
            defaultAuthority = ComplaintAuthority.UGC,
            guidanceHighlights = listOf(
                "File first with institution SGRC and note submission reference/date",
                "Escalate via https://samadhaan.ugc.ac.in if unresolved or unaddressed",
                "Attach admission ID, fee receipts, and prior written correspondence"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_anti_ragging",
            name = "Anti-Ragging Assistant",
            shortTag = "Anti-Ragging",
            description = "Immediate support, anonymous reporting options, and 24x7 National Anti-Ragging Helpline (1800-180-5522) steps.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.ANTI_RAGGING,
            guidanceHighlights = listOf(
                "Dial 1800-180-5522 (24x7 toll-free) or file at https://www.antiragging.in",
                "Preserve hostel/campus CCTV timestamps, messages, and witness names",
                "Also contact 112 immediately if physical threat is ongoing"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_student_harassment",
            name = "Student Harassment Help",
            shortTag = "Harassment",
            description = "Structured response plan for bullying, stalking, digital blackmail, or repeated campus intimidation.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "Do not delete chats/screenshots; back up URLs and timestamps safely",
                "For online harassment/extortion also report on cybercrime.gov.in / 1930",
                "Seek support from SGRC, Internal Committee (if applicable), or Police"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_fee_dispute",
            name = "Fee Dispute Assistant",
            shortTag = "Fee Dispute",
            description = "Address unfair hidden charges, admission cancellation refund delays, or withheld original certificates.",
            defaultAuthority = ComplaintAuthority.UGC,
            guidanceHighlights = listOf(
                "Collect payment receipts, prospectus fee schedule, and refund request dates",
                "Draft polite formal refund/document-return notice to Principal & Registrar",
                "Escalate via UGC e-Samadhaan (samadhaan.ugc.ac.in) if institution violates guidelines"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_scholarship_rights",
            name = "Scholarship Rights Guide",
            shortTag = "Scholarships",
            description = "Resolve stalled institute verification, NSP portal delays, or documentation issues fairly.",
            defaultAuthority = ComplaintAuthority.UNIVERSITY,
            guidanceHighlights = listOf(
                "Verify NSP / State scholarship application ID and nodal officer verification status",
                "Request written status confirmation from College Scholarship Cell",
                "Escalate to Ministry of Education / State Welfare grievance portals if stuck"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_exam_rights",
            name = "Exam Rights Assistant",
            shortTag = "Exam Rights",
            description = "Guidance for hall-ticket denial, medical absence appeals, revaluation transparency, and UFM fairness.",
            defaultAuthority = ComplaintAuthority.UNIVERSITY,
            guidanceHighlights = listOf(
                "Request written reasons if barred from sitting an exam or flagged for UFM",
                "Attach medical certificates & attendance records within university deadlines",
                "Know right to fair hearing before disciplinary/unfair-means committees"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_suspension_appeal",
            name = "Suspension Appeal Writer",
            shortTag = "Appeal",
            description = "Write a respectful, evidence-backed appeal against arbitrary suspension, rustication, or hostel eviction.",
            defaultAuthority = ComplaintAuthority.UNIVERSITY,
            guidanceHighlights = listOf(
                "Request copy of show-cause notice and inquiry record if not provided",
                "Respond point-by-point with timeline and supporting documents",
                "Submit to Principal, Management, SGRC, and affiliating University"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_discrimination",
            name = "Discrimination Complaint",
            shortTag = "Equality",
            description = "Address bias or unfair treatment based on caste, gender, religion, disability, region, or language.",
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "Document specific incidents, dates, comparative treatment, and witnesses",
                "Approach Institutional Equal Opportunity Cell / SC-ST Cell / SGRC",
                "Escalate to UGC e-Samadhaan or statutory commissions if needed"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_legal_rights_checker",
            name = "Student Legal Rights Checker",
            shortTag = "Rights Check",
            description = "Check which official India authorities, campus committees, and helplines cover a specific situation.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "Maps your scenario to Campus, University, UGC, Police, or NALSA channels",
                "Distinguishes minor (<18) and adult (18+) protections clearly",
                "Lists verified official portals only"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_evidence_checklist",
            name = "Evidence Checklist Maker",
            shortTag = "Evidence",
            description = "Build a customized checklist to preserve medical, CCTV, digital, and academic proof cleanly.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "Preserve original digital files without altering screenshots",
                "Request written CCTV preservation before automatic retention deletion",
                "Maintain an incident logbook and stamped acknowledgement folder"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_emergency_police",
            name = "Emergency Police Guide",
            shortTag = "Emergency",
            description = "Immediate safety protocol, verified India emergency numbers (112, 181, 1098, 1930), and first-hour actions.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.POLICE,
            guidanceHighlights = listOf(
                "Call 112 immediately if in physical danger on or off campus",
                "Save live location / trusted emergency contacts before traveling",
                "Keep concise factual notes ready for responders"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_women_student_safety",
            name = "Women Student Safety",
            shortTag = "Women Safety",
            description = "Guidance on Internal Committee (IC) complaints, stalking/harassment safety, Women Helpline 181, and confidential support.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "Women Helpline: 181 • Emergency: 112 • Cyber Crime: 1930",
                "Confidential campus Internal Committee / SGRC complaint options",
                "Free legal aid available for women under Legal Services Authorities framework (NALSA)"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_hostel_complaint",
            name = "Hostel Complaint Assistant",
            shortTag = "Hostel",
            description = "Address unsafe hostel conditions, warden overreach, unlawful room raids, curfew bias, or mess/deposit disputes.",
            defaultAuthority = ComplaintAuthority.COLLEGE_MANAGEMENT,
            guidanceHighlights = listOf(
                "Document maintenance hazards, warden notices, or deposit receipts",
                "Address formally to Chief Warden, Principal, and Management/SGRC",
                "Request inspection & clear timeline for corrective action"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        ),
        CollegeRightsToolDefinition(
            id = "rights_free_legal_aid",
            name = "Free Legal Aid Guide",
            shortTag = "Legal Aid",
            description = "How eligible students can access free lawyers and counseling through NALSA, SLSA, and DLSA.",
            requiresAgeGroupCheck = true,
            defaultAuthority = ComplaintAuthority.SGRC,
            guidanceHighlights = listOf(
                "NALSA Helpline: 15100 • Portal: https://nalsa.gov.in",
                "Locate your District Legal Services Authority (DLSA) or college Legal Aid Clinic",
                "Prepare ID proof, income/eligibility documents if applicable, and factual timeline"
            ),
            systemPrompt = SHARED_LEGAL_SYSTEM_GUARDRAIL
        )
    )

    fun buildEditableComplaintTemplate(
        tool: CollegeRightsToolDefinition,
        authority: ComplaintAuthority,
        ageGroup: StudentAgeGroup,
        studentName: String,
        institutionName: String,
        incidentDateLocation: String,
        incidentSummary: String,
        evidenceNotes: String
    ): String {
        val today = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        val safeName = studentName.trim().ifBlank { "[Student Name / Anonymous ID if permitted]" }
        val safeCollege = institutionName.trim().ifBlank { "[College / University Name]" }
        val safeWhenWhere = incidentDateLocation.trim().ifBlank { "[Insert Exact Date, Time & Location]" }
        val safeFacts = incidentSummary.trim().ifBlank {
            "[Write only true, chronological facts of what happened. Do not guess or exaggerate.]"
        }
        val safeEvidence = evidenceNotes.trim().ifBlank {
            "[List attached copies only, e.g., medical report, photos, fee receipt, screenshots, witness names if any.]"
        }
        val ageLine = if (tool.requiresAgeGroupCheck && ageGroup != StudentAgeGroup.UNSPECIFIED) {
            "Age Category Indicated: ${ageGroup.label}\n"
        } else {
            ""
        }

        return buildString {
            appendLine("Date: $today")
            appendLine()
            appendLine(authority.recipientHeading.replace("[College Name & Address]", safeCollege).replace("[Institution Name]", safeCollege))
            appendLine()
            appendLine("Subject: Formal Written Complaint / Grievance — ${tool.name}")
            appendLine()
            appendLine("Respected Sir/Madam,")
            appendLine()
            appendLine("I am submitting this confidential factual grievance for prompt verification and necessary action in accordance with applicable institutional and regulatory procedures.")
            appendLine()
            appendLine("1. Complainant Details:")
            appendLine("- Name / Roll No.: $safeName")
            appendLine("- Institution: $safeCollege")
            if (ageLine.isNotBlank()) append("- $ageLine")
            appendLine("- Contact Email / Phone (Confidential): [Insert Private Contact Details]")
            appendLine()
            appendLine("2. Incident Date, Time & Place:")
            appendLine("- $safeWhenWhere")
            appendLine()
            appendLine("3. Factual Statement of Incident:")
            appendLine(safeFacts)
            appendLine()
            appendLine("4. Supporting Documents / Evidence Enclosed:")
            appendLine(safeEvidence)
            appendLine()
            appendLine("5. Relief / Action Requested:")
            appendLine("- Kindly acknowledge receipt of this complaint with a dated reference number.")
            appendLine("- Kindly preserve any relevant CCTV footage or official records before deletion.")
            appendLine("- Kindly conduct an impartial inquiry and inform me of the action taken within institutional timelines.")
            appendLine()
            appendLine("Yours sincerely,")
            appendLine(safeName)
            appendLine("Signature: ______________________")
            appendLine()
            appendLine("---")
            appendLine("Official Guidance Reference: ${authority.portalHint}")
            appendLine("Source Verification Date: $VERIFIED_SOURCES_DATE | $LEGAL_INFORMATION_DISCLAIMER")
        }.trim()
    }
}
