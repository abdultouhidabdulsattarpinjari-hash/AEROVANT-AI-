package com.example.model

enum class StudentAgeGroup(val id: String, val label: String, val guidanceNote: String) {
    MINOR_UNDER_18(
        id = "minor",
        label = "Below 18 (Minor)",
        guidanceNote = "Child protection safeguards apply. Inform a trusted parent/guardian immediately and Childline 1098 / Emergency 112 can assist alongside school/college authorities."
    ),
    ADULT_18_PLUS(
        id = "adult",
        label = "18 or Above (Adult)",
        guidanceNote = "Adult student grievance, UGC Student Grievance Redressal Committee (SGRC), police station reporting, and NALSA free legal aid options apply."
    ),
    UNSPECIFIED(
        id = "unspecified",
        label = "Select Age Group",
        guidanceNote = "Select Minor (<18) or Adult (18+) so age-appropriate safety and reporting options are shown accurately."
    )
}

enum class ComplaintAuthority(
    val id: String,
    val displayName: String,
    val recipientHeading: String,
    val portalHint: String
) {
    PRINCIPAL(
        id = "principal",
        displayName = "Principal",
        recipientHeading = "To,\nThe Principal,\n[College Name & Address]",
        portalHint = "Submit in writing and keep a stamped/dated acknowledgement receipt."
    ),
    COLLEGE_MANAGEMENT(
        id = "college_management",
        displayName = "College Management",
        recipientHeading = "To,\nThe Chairperson / Secretary / Managing Trustee,\n[College Trust / Management Name]",
        portalHint = "Escalate if Principal-level action is delayed or involves administrative staff."
    ),
    UNIVERSITY(
        id = "university",
        displayName = "University",
        recipientHeading = "To,\nThe Vice-Chancellor / Registrar,\n[Affiliating University Name]",
        portalHint = "Affiliated colleges fall under the affiliating University's academic & disciplinary oversight."
    ),
    SGRC(
        id = "sgrc",
        displayName = "Student Grievance Redressal Committee",
        recipientHeading = "To,\nThe Chairperson, Student Grievance Redressal Committee (SGRC),\n[Institution Name]",
        portalHint = "UGC Redressal of Grievances of Students Regulations provide institutional SGRC & Ombudsperson review."
    ),
    UGC(
        id = "ugc",
        displayName = "UGC",
        recipientHeading = "To,\nThe Secretary / Grievance Cell,\nUniversity Grants Commission (UGC), New Delhi",
        portalHint = "Use official UGC e-Samadhaan portal: https://samadhaan.ugc.ac.in (last verified: 2026-01-15)."
    ),
    POLICE(
        id = "police",
        displayName = "Police",
        recipientHeading = "To,\nThe Station House Officer (SHO),\n[Local Police Station Name & City]",
        portalHint = "For immediate physical danger dial 112. Request a stamped General Diary / complaint receipt."
    ),
    ANTI_RAGGING(
        id = "anti_ragging",
        displayName = "Anti-Ragging Authorities",
        recipientHeading = "To,\nThe Anti-Ragging Committee / National Anti-Ragging Helpline Cell,\n[Institution / UGC Anti-Ragging Monitoring Agency]",
        portalHint = "24x7 National Anti-Ragging Helpline: 1800-180-5522 • Portal: https://www.antiragging.in"
    )
}

data class VerifiedLegalSource(
    val id: String,
    val authorityName: String,
    val url: String,
    val scopeSummary: String,
    val lastVerifiedDate: String
)

data class EmergencyHelpline(
    val id: String,
    val name: String,
    val number: String,
    val description: String,
    val isTollFree: Boolean = true
)

data class CollegeRightsToolDefinition(
    val id: String,
    val name: String,
    val shortTag: String,
    val description: String,
    val requiresAgeGroupCheck: Boolean = false,
    val defaultAuthority: ComplaintAuthority = ComplaintAuthority.SGRC,
    val supportsLocalTemplate: Boolean = true,
    val creditCost: Int = 2,
    val guidanceHighlights: List<String>,
    val systemPrompt: String
)
