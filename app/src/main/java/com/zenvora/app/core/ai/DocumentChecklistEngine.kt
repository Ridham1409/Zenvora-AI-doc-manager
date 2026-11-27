package com.zenvora.app.core.ai

import android.content.Context
import android.net.Uri
import com.zenvora.app.core.ai.openrouter.OpenRouterClient
import com.zenvora.app.core.ai.openrouter.OpenRouterConfig
import com.zenvora.app.core.ai.openrouter.OpenRouterMessage
import com.zenvora.app.core.ai.openrouter.OpenRouterResult
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.db.dao.DocumentDao
import com.zenvora.app.data.local.db.dao.FolderDao
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.db.entity.FolderEntity
import com.zenvora.app.data.local.storage.DocumentStorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class RequirementType {
    MANDATORY,
    OPTIONAL
}

data class ChecklistItem(
    val name: String,
    val description: String,
    val requirementType: RequirementType,
    val matchedDocument: DocumentEntity? = null,
    val isPresentInLibrary: Boolean = false
)

data class ChecklistProposal(
    val title: String,
    val purpose: String,
    val jurisdiction: String,
    val items: List<ChecklistItem>,
    val suggestedFolderName: String,
    val matchingDocumentsToCopy: List<DocumentEntity>,
    val customAiResponseText: String? = null
)

data class FolderCopyResult(
    val success: Boolean,
    val folderId: String,
    val folderName: String,
    val copiedDocumentCount: Int,
    val message: String
)

@Singleton
class DocumentChecklistEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documentDao: DocumentDao,
    private val folderDao: FolderDao,
    private val storageManager: DocumentStorageManager,
    private val openRouterClient: OpenRouterClient,
    private val openRouterConfig: OpenRouterConfig,
    private val dispatchers: DispatcherProvider
) {

    /**
     * Determines whether the user query is asking for a document checklist.
     */
    fun isChecklistQuery(query: String): Boolean = Companion.isChecklistQuery(query)

    companion object {
        fun isChecklistQuery(query: String): Boolean {
            val q = query.lowercase(Locale.ROOT)
            return q.contains("apply") || q.contains("applying") || q.contains("documents needed") ||
                    q.contains("documents required") || q.contains("checklist") || q.contains("what documents") ||
                    q.contains("kaaya kagad") || q.contains("dastavej") || q.contains("kya kagaz") ||
                    q.contains("documents to take") || q.contains("documents should i take") ||
                    q.contains("કયા ડોક્યુમેન્ટ") || q.contains("કયા કાગળો") || q.contains("દસ્તાવેજ")
        }
    }

    /**
     * Generates a checklist strictly grounded in india_document_requirements.csv
     * for a specific CSV service & scenario (with bracketed examples).
     * Leaves checkboxes unchecked by default until the user explicitly analyzes their vault.
     */
    suspend fun generateServiceChecklist(
        service: String,
        scenario: String? = null
    ): ChecklistProposal = withContext(dispatchers.default) {
        val csvSpecs = IndiaDocumentKnowledgeBase.buildChecklistItemsForService(context, service, scenario)
        val cleanTitle = if (!scenario.isNullOrBlank()) "$service — $scenario" else service
        val checklistItems = if (csvSpecs.isNotEmpty()) {
            csvSpecs.map { spec ->
                ChecklistItem(
                    name = spec.name,
                    description = spec.description,
                    requirementType = spec.requirementType,
                    matchedDocument = null,
                    isPresentInLibrary = false
                )
            }
        } else {
            generateChecklist(service).items
        }
        ChecklistProposal(
            title = cleanTitle,
            purpose = cleanTitle,
            jurisdiction = "India (Indicative Reference Only)",
            items = checklistItems,
            suggestedFolderName = service,
            matchingDocumentsToCopy = emptyList()
        )
    }

    /**
     * Generates a grounded checklist for a given application purpose.
     * Queries IndiaDocumentKnowledgeBase (official CSV dataset) first, falling back to curated templates.
     * Does NOT auto-check documents until the user runs "Analyze Which Documents I Have".
     */
    suspend fun generateChecklist(userQuery: String): ChecklistProposal = withContext(dispatchers.default) {
        val q = userQuery.lowercase(Locale.ROOT)

        // Priority 1: Exact Official CSV Knowledge Base match (with bracketed examples)
        val csvMatch = IndiaDocumentKnowledgeBase.findMatchingService(context, userQuery)
        if (csvMatch != null) {
            val (service, scenario) = csvMatch
            val csvSpecs = IndiaDocumentKnowledgeBase.buildChecklistItemsForService(context, service, scenario)
            if (csvSpecs.isNotEmpty()) {
                val displayTitle = if (!scenario.isNullOrBlank() && scenario != "All") "$service ($scenario)" else service
                val queryTokens = q.split(Regex("\\s+"))
                val hasGujarati = userQuery.any { it in '\u0A80'..'\u0AFF' } ||
                    listOf("mara", "maru", "mate", "joie", "joiye", "che", "kagad", "kya", "dastavej", "aapo").any { queryTokens.contains(it) }
                val aiText = if (hasGujarati) {
                    "આ **$displayTitle** માટે સૂચક (indicative) દસ્તાવેજોની યાદી છે. નિયમો બદલાઈ શકે છે અને માત્ર આટલા જ દસ્તાવેજો જરૂરી છે એવો અમારો દાવો નથી — કૃપા કરીને સત્તાવાર પોર્ટલ પર ચકાસો:"
                } else {
                    "Here is an indicative reference checklist for **$displayTitle** (rules may change and Zenvora does not claim these are the only required documents — always verify on the official portal):"
                }
                return@withContext ChecklistProposal(
                    title = displayTitle,
                    purpose = displayTitle,
                    jurisdiction = "India (Indicative Reference Only)",
                    items = csvSpecs.map {
                        ChecklistItem(
                            name = it.name,
                            description = it.description,
                            requirementType = it.requirementType,
                            matchedDocument = null,
                            isPresentInLibrary = false
                        )
                    },
                    suggestedFolderName = service,
                    matchingDocumentsToCopy = emptyList(),
                    customAiResponseText = aiText
                )
            }
        }

        // 1. Determine Purpose with precision disambiguation (Aviation vs Driving, LLP vs General, etc.)
        val (purpose, folderName) = when {
            // Aviation & Pilot License (strictly word-boundary matched so "apply" does not match "ppl")
            Regex("\\b(airplane|aeroplane|pilot|aircraft|cpl|ppl|spl|flying\\s+license|dgca)\\b").containsMatchIn(q) ->
                Pair("Commercial Pilot / Aviation License (DGCA)", "Pilot License Application")

            // LLP (Limited Liability Partnership) Business Registration
            Regex("\\b(llp|limited\\s+liability\\s+partnership)\\b").containsMatchIn(q) ->
                Pair("LLP Business Registration (MCA)", "LLP Registration Documents")

            // Private Limited Company Incorporation
            q.contains("pvt ltd") || q.contains("private limited") || q.contains("company registration") || q.contains("incorporation") || q.contains("spice+") ->
                Pair("Private Limited Company Incorporation (MCA)", "Company Incorporation Documents")

            // Divorce Petition (Family Court / Mutual Consent)
            q.contains("divorce") || q.contains("chhutacheda") || q.contains("chuta cheda") || q.contains("છૂટાછેડા") ||
                    q.contains("છુટાછેડા") || q.contains("તલાક") || q.contains("talaq") || q.contains("separation") ->
                Pair("Divorce Petition (Family Court)", "Divorce Petition Documents")

            // Marriage Registration & Court Marriage (Special Marriage Act / Registrar)
            q.contains("marriage") || q.contains("court marriage") || q.contains("shadi") ||
                    q.contains("vivah") || q.contains("nikah") || q.contains("લગ્ન") ->
                Pair("Marriage Registration", "Marriage Registration Documents")

            // GST Registration
            q.contains("gst") || q.contains("જીએસટી") ->
                Pair("GST Registration", "GST Registration Documents")

            // MSME / Udyam
            q.contains("msme") || q.contains("udyam") || q.contains("small business") || q.contains("ઉદ્યોગ આધાર") || q.contains("ઉદ્યમ") ->
                Pair("MSME Udyam Registration", "MSME Udyam Documents")

            // Shop & Establishment Act (Gumastadhara)
            q.contains("gumasta") || q.contains("gumastadhara") || q.contains("shop act") || q.contains("ગુમાસ્તા") || q.contains("ગુમાસ્તાધારા") ->
                Pair("Shop & Establishment (Gumastadhara)", "Gumastadhara Documents")

            // FSSAI Food License
            q.contains("fssai") || q.contains("food license") || q.contains("food licence") || q.contains("ફૂડ લાયસન્સ") ->
                Pair("FSSAI Food Safety License", "FSSAI License Documents")

            // Property Sale Deed / Dastavej (જમીન/મકાન દસ્તાવેજ)
            q.contains("property") || q.contains("sale deed") || q.contains("registry") || q.contains("dastavej") ||
                    q.contains("જમીન") || q.contains("દસ્તાવેજ રજિસ્ટ્રેશન") ->
                Pair("Property Sale Deed Registration", "Property Registration Documents")

            // Legal Heir Certificate / Pedhinamu (વારસાઈ આંબો)
            q.contains("legal heir") || q.contains("succession") || q.contains("pedhinamu") || q.contains("વારસાઈ") || q.contains("પેઢીનામું") ->
                Pair("Legal Heir Certificate (Pedhinamu)", "Legal Heir Documents")

            // Name Change in Official Gazette
            q.contains("name change") || q.contains("gazette") || q.contains("નામ બદલવું") || q.contains("ગેઝેટ") ->
                Pair("Name Change Gazette Notification", "Name Change Documents")

            // Driving Licence Application (strictly road vehicles)
            q.contains("driving licence") || q.contains("driving license") || q.contains("rto licence") || q.contains("rto license") ||
                    q.contains("વાહન લાયસન્સ") || q.contains("ડ્રાઇવિંગ લાયસન્સ") || q.contains("car license") || q.contains("bike license") ||
                    ((q.contains("license") || q.contains("licence") || q.contains("લાયસન્સ")) && !q.contains("pilot") && !q.contains("airplane") && !q.contains("food")) ->
                Pair("Driving Licence Application", "Driving Licence Application")

            // Passport Application / Renewal
            q.contains("passport") || q.contains("પાસપોર્ટ") ->
                Pair("Passport Application", "Passport Application")

            // College / University Admission
            q.contains("college") || q.contains("admission") || q.contains("university") || q.contains("school") || q.contains("કોલેજ") ->
                Pair("College Admission", "College Admission Documents")

            // Loan Application
            q.contains("loan") || q.contains("home loan") || q.contains("personal loan") || q.contains("લોન") ->
                Pair("Loan Application", "Loan Application Documents")

            // Visa Application
            q.contains("visa") || q.contains("વીઝા") ->
                Pair("Visa Application", "Visa Application Documents")

            // PAN Card Application
            q.contains("pan") || q.contains("પાન કાર્ડ") ->
                Pair("PAN Card Application", "PAN Card Application")

            // Voter ID Application
            q.contains("voter") || q.contains("election card") || q.contains("ચૂંટણી કાર્ડ") ->
                Pair("Voter ID Application", "Voter ID Application")

            // Ayushman Bharat PM-JAY Card
            q.contains("ayushman") || q.contains("pmjay") || q.contains("આયુષ્માન") ->
                Pair("Ayushman Bharat PM-JAY Card", "Ayushman Bharat Documents")

            // UPSC Civil Services Exam
            Regex("\\bupsc\\b").containsMatchIn(q) || q.contains("civil services") || q.contains("ias") ->
                Pair("UPSC Civil Services Exam", "UPSC Exam Documents")

            // JEE Main / Advanced
            Regex("\\bjee\\b").containsMatchIn(q) || q.contains("joint entrance") ->
                Pair("JEE Main / Advanced Application", "JEE Application Documents")

            // NEET UG Medical Entrance
            Regex("\\bneet\\b").containsMatchIn(q) || q.contains("medical entrance") ->
                Pair("NEET UG Application", "NEET Application Documents")

            // HSC 12th Board Exam
            Regex("\\bhsc\\b").containsMatchIn(q) || q.contains("12th") || q.contains("class 12") ->
                Pair("HSC (12th Board) Documents", "HSC 12th Documents")

            // SSC 10th Board Exam
            Regex("\\bssc\\b").containsMatchIn(q) || q.contains("10th") || q.contains("class 10") ->
                Pair("SSC (10th Board) Documents", "SSC 10th Documents")

            // ITR / Income Tax Filing
            Regex("\\bitr\\b").containsMatchIn(q) || q.contains("income tax return") || q.contains("tax filing") ->
                Pair("Income Tax Return (ITR) Filing", "ITR Filing Documents")

            else -> Pair(userQuery.trim().takeIf { it.isNotBlank() && it.length <= 50 } ?: "Application Document Checklist", "Application Documents")
        }

        // 2. Generate Standard Grounded Checklist Template
        val baseItems = when (purpose) {
            "Commercial Pilot / Aviation License (DGCA)" -> listOf(
                ChecklistTemplateItem(
                    name = "DGCA Class 2 Medical Assessment",
                    description = "Conducted by DGCA empanelled medical examiners",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("class 2 medical", "dgca medical", "medical assessment")
                ),
                ChecklistTemplateItem(
                    name = "DGCA Class 1 Medical Assessment",
                    description = "Required for CPL issuance by IAM/AFCME centres",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("class 1 medical", "iam", "afcme")
                ),
                ChecklistTemplateItem(
                    name = "10+2 Marksheet & Passing (Physics & Mathematics)",
                    description = "Verified by COBSE/CBSE board with Physics and Maths",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("12th marksheet", "hsc marksheet", "physics", "mathematics", "senior secondary")
                ),
                ChecklistTemplateItem(
                    name = "DGCA Computer Number Registration",
                    description = "Unique candidate ID issued via eGCA Pariksha portal",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("computer number", "egca", "pariksha portal")
                ),
                ChecklistTemplateItem(
                    name = "Valid Passport (Proof of Indian Nationality)",
                    description = "Must have at least 1 year validity remaining",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport", "republic of india passport")
                ),
                ChecklistTemplateItem(
                    name = "Police Verification Certificate (PVC)",
                    description = "Character and antecedent verification for airport access",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("police verification", "pvc", "police clearance", "pcc")
                ),
                ChecklistTemplateItem(
                    name = "Flying Hours Logbook & Records",
                    description = "Certified flight time hours signed by Chief Flight Instructor (CFI)",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("flight logbook", "logbook", "flying hours")
                ),
                ChecklistTemplateItem(
                    name = "RTR(A) Radio Telephony License",
                    description = "Issued by Wireless Planning and Coordination (WPC) wing",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("rtr", "wpc", "radio telephony")
                ),
                ChecklistTemplateItem(
                    name = "Formal Passport Size Photos (White Shirt & Tie)",
                    description = "Recent color photos against clean white background",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo", "pilot photo")
                )
            )

            "LLP Business Registration (MCA)" -> listOf(
                ChecklistTemplateItem(
                    name = "PAN Card of All Designated Partners",
                    description = "Mandatory permanent account number for all partners",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan card", "income tax department", "permanent account number")
                ),
                ChecklistTemplateItem(
                    name = "Identity Proof of Partners (Aadhaar / Voter ID / Passport)",
                    description = "Government photo identity proof of each partner",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "passport", "voter id")
                ),
                ChecklistTemplateItem(
                    name = "Address Proof of Partners (Bank Statement / Utility Bill)",
                    description = "Recent bank statement or electricity bill within last 2 months",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bank statement", "bank passbook", "electricity bill", "utility bill")
                ),
                ChecklistTemplateItem(
                    name = "Digital Signature Certificate (Class 3 DSC)",
                    description = "Digital signature token for designated partners to sign MCA forms",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("dsc", "digital signature", "class 3")
                ),
                ChecklistTemplateItem(
                    name = "Director Identification Number (DIN / DPIN)",
                    description = "DPIN for designated partners from Ministry of Corporate Affairs",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("dpin", "din", "mca")
                ),
                ChecklistTemplateItem(
                    name = "Registered Office Address Proof (Electricity / Gas / Tax Bill)",
                    description = "Recent utility bill of registered office premises within 2 months",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "property tax", "light bill", "water bill")
                ),
                ChecklistTemplateItem(
                    name = "Rent Agreement + No Objection Certificate (NOC) from Landlord",
                    description = "Registered rent deed and owner NOC permitting commercial business use",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("rent agreement", "noc", "lease deed", "landlord noc")
                ),
                ChecklistTemplateItem(
                    name = "Draft LLP Agreement (Form 3 MCA)",
                    description = "Mutual rights and duties agreement executed on required stamp paper",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("llp agreement", "partnership deed", "form 3")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs of Partners",
                    description = "Recent color photos of all proposed designated partners",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo", "photo copy")
                )
            )

            "Private Limited Company Incorporation (MCA)" -> listOf(
                ChecklistTemplateItem(
                    name = "Class 3 Digital Signature Certificate (DSC) for Directors",
                    description = "Required to sign electronic SPICe+ Part B incorporation forms",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("dsc", "digital signature")
                ),
                ChecklistTemplateItem(
                    name = "PAN Card of all Proposed Directors & Shareholders",
                    description = "Mandatory PAN for Indian nationals",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan card", "permanent account number")
                ),
                ChecklistTemplateItem(
                    name = "Identity Proof (Aadhaar / Voter ID / Passport) of Directors",
                    description = "Self-attested government photo ID proof",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "passport", "voter id")
                ),
                ChecklistTemplateItem(
                    name = "Residential Address Proof (Bank Statement / Mobile / Light Bill)",
                    description = "Must not be older than 2 months",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bank statement", "electricity bill", "utility bill")
                ),
                ChecklistTemplateItem(
                    name = "Registered Office Proof (Electricity Bill + Rent Agreement + NOC)",
                    description = "Commercial premise proof with owner consent NOC",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("rent agreement", "noc", "electricity bill")
                ),
                ChecklistTemplateItem(
                    name = "Memorandum of Association (MOA) & Articles of Association (AOA)",
                    description = "Charter documents defining company objects and internal rules",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("moa", "aoa", "memorandum", "articles of association")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs of Directors",
                    description = "White background passport photographs",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                )
            )

            "Divorce Petition (Family Court)" -> listOf(
                ChecklistTemplateItem(
                    name = "Original Marriage Registration Certificate",
                    description = "Issued by Registrar of Marriages or local municipal authority",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("marriage certificate", "marriage registration", "nikahnama", "lagna nondhani")
                ),
                ChecklistTemplateItem(
                    name = "Wedding Photographs & Marriage Invitation Card",
                    description = "Proof establishing ceremony and date of marriage",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("wedding photo", "kankotri", "invitation card", "marriage photo")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Identity of Husband and Wife (Aadhaar / Voter ID)",
                    description = "Government photo ID of both spouses",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Current Residential Address of both Spouses",
                    description = "Utility bill, rent agreement, or passport",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "rent agreement", "light bill", "bank passbook")
                ),
                ChecklistTemplateItem(
                    name = "Proof of 1+ Year Separate Living (Mutual Consent Sec 13B)",
                    description = "Affidavit / separate residential lease proving non-cohabitation",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("separation proof", "lease agreement", "affidavit", "rent receipt")
                ),
                ChecklistTemplateItem(
                    name = "Income Tax Returns & Bank Statements (Last 3 Years)",
                    description = "Required for maintenance, alimony, and financial settlement assessment",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("itr", "income tax return", "bank statement", "salary slip")
                ),
                ChecklistTemplateItem(
                    name = "Mutual Settlement Agreement (Alimony, Streedhan & Assets)",
                    description = "Consent terms detailing asset division, one-time settlement, or waivers",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("settlement agreement", "consent terms", "alimony", "streedhan")
                ),
                ChecklistTemplateItem(
                    name = "Child Custody & Visitation Terms Agreement (if children)",
                    description = "Legal arrangement for minor children welfare and educational expenses",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("custody agreement", "child custody", "birth certificate")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs of Spouses (4 copies each)",
                    description = "Affixed onto petition and court records",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                )
            )

            "Marriage Registration" -> listOf(
                ChecklistTemplateItem(
                    name = "Joint Marriage Registration Application Form",
                    description = "Duly filled and signed by both husband and wife",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("marriage form", "application form", "registration form")
                ),
                ChecklistTemplateItem(
                    name = "Marriage Invitation Card & Wedding Photos",
                    description = "Showing bride and groom during ceremony",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("wedding card", "kankotri", "wedding photos", "marriage invitation")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Age: Groom (21+) & Bride (18+)",
                    description = "Birth Certificate, 10th Passing Certificate, or Passport",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("birth certificate", "10th marksheet", "school leaving", "passport")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Address of Husband & Wife",
                    description = "Aadhaar Card, Voter ID, or Electricity Bill",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "electricity bill")
                ),
                ChecklistTemplateItem(
                    name = "Identity & Address Proof of 3 Independent Witnesses",
                    description = "Aadhaar Card or Voter ID of witnesses present during marriage",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("witness aadhaar", "witness id", "aadhaar", "voter id")
                ),
                ChecklistTemplateItem(
                    name = "Joint Affidavit on Notarized Stamp Paper",
                    description = "Affirming date, place of marriage, and martial status at marriage",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("affidavit", "stamp paper", "notary")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs (Couple & Witnesses)",
                    description = "Individual photos and joint wedding photo",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo", "joint photo")
                )
            )

            "GST Registration" -> listOf(
                ChecklistTemplateItem(
                    name = "PAN Card of Business / Proprietor",
                    description = "Permanent Account Number of entity or applicant",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan card", "permanent account number")
                ),
                ChecklistTemplateItem(
                    name = "Aadhaar Card of Proprietor / Partners / Directors",
                    description = "Aadhaar with active mobile linking for Aadhaar authentication",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Business Constitution (Partnership Deed / COI)",
                    description = "Certificate of Incorporation or Partnership deed (not required for proprietorship)",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("partnership deed", "certificate of incorporation", "coi")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Principal Place of Business (Electricity Bill + NOC / Rent Deed)",
                    description = "Electricity bill within last 2 months and rent agreement with owner NOC",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "rent agreement", "noc", "property tax")
                ),
                ChecklistTemplateItem(
                    name = "Bank Account Proof (Cancelled Cheque / Bank Statement with IFSC)",
                    description = "Showing business name, account number, and IFSC code",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("cancelled cheque", "bank statement", "passbook")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photo of Authorized Signatory",
                    description = "Clear color photo under 100 KB JPEG format",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                ),
                ChecklistTemplateItem(
                    name = "Letter of Authorization / Board Resolution for Signatory",
                    description = "Authorizing person to manage GST portal filings",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("board resolution", "authorization letter")
                )
            )

            "MSME Udyam Registration" -> listOf(
                ChecklistTemplateItem(
                    name = "Aadhaar Card of Business Owner / Managing Partner",
                    description = "Mandatory for Aadhaar OTP validation on Udyam portal",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "PAN Card of Enterprise / Proprietor",
                    description = "Mandatory for all registered enterprises",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan card")
                ),
                ChecklistTemplateItem(
                    name = "Bank Account Details (Account Number & IFSC Code)",
                    description = "Primary bank account of the enterprise",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bank statement", "cancelled cheque", "passbook")
                ),
                ChecklistTemplateItem(
                    name = "Business Premises Address & Plant Location Proof",
                    description = "Physical address where business operates",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "rent agreement", "tax receipt")
                ),
                ChecklistTemplateItem(
                    name = "National Industrial Classification (NIC Code)",
                    description = "2-digit and 4-digit code specifying business activity",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("nic code", "business activity")
                )
            )

            "Shop & Establishment (Gumastadhara)" -> listOf(
                ChecklistTemplateItem(
                    name = "Photo of Shop Front with Signboard in Gujarati / Regional Language",
                    description = "Clear photograph showing business name board prominently",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("shop photo", "front photo", "signboard")
                ),
                ChecklistTemplateItem(
                    name = "Identity Proof of Owner (Aadhaar Card / PAN Card)",
                    description = "Government photo ID of applicant",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Address Proof of Business Premises (Electricity Bill / Municipal Tax Bill)",
                    description = "Recent bill proving lawful possession",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "light bill", "property tax", "tax bill")
                ),
                ChecklistTemplateItem(
                    name = "Rent Agreement + Landlord NOC (if premises is rented)",
                    description = "Commercial rent deed signed by landlord",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("rent agreement", "landlord noc", "noc")
                ),
                ChecklistTemplateItem(
                    name = "List of Employees with Designation and Wage Details",
                    description = "If business employs staff or workers",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("employee list", "staff details")
                )
            )

            "FSSAI Food Safety License" -> listOf(
                ChecklistTemplateItem(
                    name = "Passport Photo of Food Business Operator (FBO)",
                    description = "Clear front-facing color photo",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                ),
                ChecklistTemplateItem(
                    name = "Government Photo ID (Aadhaar / Voter ID / PAN)",
                    description = "Identity verification of applicant",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Premises Possession (Electricity Bill / Rent Agreement + NOC)",
                    description = "Utility bill or registered lease deed",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "rent agreement", "noc")
                ),
                ChecklistTemplateItem(
                    name = "List of Food Product Categories & Planned Capacity",
                    description = "Detailing items manufactured, packed, or served",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("food categories", "product list", "menu")
                ),
                ChecklistTemplateItem(
                    name = "Water Quality Potability Test Report (Certified Lab)",
                    description = "Required for food preparation and processing units",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("water report", "potability report", "lab test")
                ),
                ChecklistTemplateItem(
                    name = "Food Safety Management System (FSMS) Plan / Declaration",
                    description = "Form B self-declaration of hygienic standards",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("fsms", "food safety declaration")
                )
            )

            "Property Sale Deed Registration" -> listOf(
                ChecklistTemplateItem(
                    name = "Chain of Prior Title Deeds & Ownership Documents",
                    description = "Original parent documents showing link of title",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("title deed", "sale deed", "dastavej", "index 2")
                ),
                ChecklistTemplateItem(
                    name = "Latest 7/12 & 8-A Extracts / City Survey Property Card",
                    description = "Recent revenue extract (within 3 months)",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("7/12", "8-a", "property card", "city survey", "satbara")
                ),
                ChecklistTemplateItem(
                    name = "Approved Layout Plan / Building Completion Certificate",
                    description = "Sanctioned plan from municipality / development authority",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("approved plan", "layout plan", "completion certificate", "bu permission")
                ),
                ChecklistTemplateItem(
                    name = "PAN and Aadhaar Cards of Buyer & Seller",
                    description = "Mandatory for registration and TDS Section 194-IA compliance",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan card", "aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Identity & Aadhaar Proof of 2 Independent Witnesses",
                    description = "Witnesses must be present with physical ID at Sub-Registrar office",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("witness id", "witness aadhaar", "aadhaar")
                ),
                ChecklistTemplateItem(
                    name = "E-Stamp Paper / Stamp Duty & Registration Fee Receipt",
                    description = "Payment receipt via Cyber Treasury / e-Stamping portal",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("e-stamp", "stamp duty", "challan receipt")
                ),
                ChecklistTemplateItem(
                    name = "Non-Agricultural (NA) Order / Society NOC",
                    description = "NA conversion order or society transfer NOC (if applicable)",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("na order", "society noc", "noc")
                )
            )

            "Legal Heir Certificate (Pedhinamu)" -> listOf(
                ChecklistTemplateItem(
                    name = "Original Death Certificate of the Deceased",
                    description = "Issued by Municipal Corporation / Gram Panchayat",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("death certificate", "death cert", "maran dakhlo")
                ),
                ChecklistTemplateItem(
                    name = "Identity & Aadhaar Proof of all Surviving Legal Heirs",
                    description = "Aadhaar cards of spouse, children, and parents",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Family Tree Affidavit (Pedhinamu / વારસાઈ આંબો)",
                    description = "Notarized affidavit signed before Talati / Mamlatdar / Notary",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pedhinamu", "family tree", "varasai", "affidavit")
                ),
                ChecklistTemplateItem(
                    name = "Residential Proof of Deceased & Legal Heirs",
                    description = "Electricity bill, ration card, or voter list extract",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "ration card", "light bill")
                ),
                ChecklistTemplateItem(
                    name = "No Objection Certificate (NOC) from Other Heirs (if transferring)",
                    description = "Affidavit consenting to property transfer to one heir",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("noc affidavit", "noc", "hak kami")
                )
            )

            "Name Change Gazette Notification" -> listOf(
                ChecklistTemplateItem(
                    name = "Affidavit of Name Change signed before Magistrate / Notary",
                    description = "Declaring old name, new name, and valid reason for change",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("name change affidavit", "affidavit", "notary affidavit")
                ),
                ChecklistTemplateItem(
                    name = "Original Newspaper Advertisements (1 English + 1 Regional Daily)",
                    description = "Full page newspaper clippings showing name change publication",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("newspaper", "paper clipping", "advertisement")
                ),
                ChecklistTemplateItem(
                    name = "Prescribed Gazette Application Form (Duly Signed)",
                    description = "Official proforma for Central or State Government Gazette",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("gazette form", "application form")
                ),
                ChecklistTemplateItem(
                    name = "Identity & Address Proof (Aadhaar / Voter ID / Passport)",
                    description = "Showing original/old name of applicant",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "passport")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs (2 copies self-attested)",
                    description = "Recent passport photos cross-signed on back",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                ),
                ChecklistTemplateItem(
                    name = "Fee Payment Receipt (Bharatkosh / Demand Draft)",
                    description = "Official payment receipt for gazette publication fees",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bharatkosh", "payment receipt", "challan")
                )
            )

            "Driving Licence Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Proof of Identity (Aadhaar / Voter ID / Passport)",
                    description = "Government-issued photo identification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "election commission", "passport", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Address (Electricity Bill / Ration Card / Aadhaar)",
                    description = "Current residential address proof",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "light bill", "water bill", "gas bill", "ration card", "aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Age / Date of Birth (Birth Certificate / School Leaving)",
                    description = "Official certificate verifying age 18+",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("birth certificate", "school leaving", "10th marksheet", "ssc marksheet")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs",
                    description = "Recent colour passport-size photographs (3 copies)",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo", "passport size photograph")
                ),
                ChecklistTemplateItem(
                    name = "Medical Certificate (Form 1A)",
                    description = "Signed by registered medical practitioner (if 40+ or commercial)",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("medical certificate", "form 1a", "form 1-a", "doctor certificate")
                )
            )

            "Passport Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Proof of Identity (Aadhaar / Voter ID / PAN Card)",
                    description = "Valid government photo identity",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Address (Electricity Bill / Bank Statement / Water Bill / Aadhaar)",
                    description = "Recent proof of residence within 3 months",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "light bill", "water bill", "gas bill", "bank passbook", "bank statement", "aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Date of Birth (Birth Certificate / 10th Marksheet)",
                    description = "Birth certificate or secondary school certificate",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("birth certificate", "school leaving", "10th marksheet", "ssc marksheet")
                ),
                ChecklistTemplateItem(
                    name = "Non-ECR Category Proof (Graduation Degree / 10th Pass Certificate)",
                    description = "Required for Emigration Check Not Required status",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("graduation certificate", "degree certificate", "10th marksheet", "ssc marksheet")
                )
            )

            "College Admission" -> listOf(
                ChecklistTemplateItem(
                    name = "Class 10th Marksheet & Passing Certificate",
                    description = "Proof of date of birth and secondary education",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("10th marksheet", "ssc marksheet", "secondary marksheet")
                ),
                ChecklistTemplateItem(
                    name = "Class 12th Marksheet & Passing Certificate",
                    description = "Higher secondary passing certificate",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("12th marksheet", "hsc marksheet", "senior secondary")
                ),
                ChecklistTemplateItem(
                    name = "School Leaving Certificate / Transfer Certificate (LC/TC)",
                    description = "Original transfer certificate from previous institution",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("school leaving", "leaving certificate", "transfer certificate", "tc", "lc")
                ),
                ChecklistTemplateItem(
                    name = "Migration Certificate",
                    description = "Required if changing education board or university",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("migration certificate", "migration")
                ),
                ChecklistTemplateItem(
                    name = "Caste / Category Certificate (SC/ST/OBC/EWS)",
                    description = "Required for reservation category candidates",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("caste certificate", "ews certificate", "obc certificate", "ncl")
                ),
                ChecklistTemplateItem(
                    name = "Aadhaar Card of Student",
                    description = "Identity verification and ABC ID creation",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs (6 copies)",
                    description = "Recent color photos against light background",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                )
            )

            "Loan Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Proof of Identity (PAN Card & Aadhaar Card)",
                    description = "Mandatory KYC identification for borrower and co-applicant",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan card", "aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Residence (Electricity Bill / Passport / Aadhaar)",
                    description = "Recent address verification within 2 months",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "light bill", "passport", "aadhaar")
                ),
                ChecklistTemplateItem(
                    name = "Salary Slips (Last 3-6 Months) or Form 16",
                    description = "Proof of stable monthly employment income",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("salary slip", "payslip", "form 16", "salary certificate")
                ),
                ChecklistTemplateItem(
                    name = "Bank Statements (Last 6 Months)",
                    description = "Showing salary credits or business operations",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bank statement", "passbook", "bank passbook")
                ),
                ChecklistTemplateItem(
                    name = "Income Tax Returns (ITR-V) for Last 2-3 Years",
                    description = "With computation of income sheet",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("itr", "income tax return", "itr-v", "tax computation")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs of Applicants",
                    description = "Affixed on loan application form",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                )
            )

            "Visa Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Original Passport (Min 6 Months Validity & 2 Blank Pages)",
                    description = "Physical valid international passport",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport", "republic of india passport")
                ),
                ChecklistTemplateItem(
                    name = "Visa Application Form (Duly Completed & Signed)",
                    description = "Official visa proforma for embassy / consulate",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("visa form", "application form")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photos (Per Embassy Specifications)",
                    description = "White background matte/glossy photographs (35mm x 45mm)",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo", "visa photo")
                ),
                ChecklistTemplateItem(
                    name = "Bank Statements (Last 6 Months Certified by Bank)",
                    description = "Proof of sufficient financial means for travel",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bank statement", "bank passbook")
                ),
                ChecklistTemplateItem(
                    name = "Income Tax Returns (ITR-V) for Last 2-3 Years",
                    description = "Proof of financial ties in India",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("itr", "income tax return")
                ),
                ChecklistTemplateItem(
                    name = "Travel Itinerary & Confirmed Roundtrip Flights",
                    description = "Flight reservation showing departure and return dates",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("flight ticket", "itinerary", "air ticket")
                ),
                ChecklistTemplateItem(
                    name = "Confirmed Hotel Accommodation Bookings",
                    description = "Hotel confirmation or host sponsorship letter",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("hotel booking", "accommodation", "hotel voucher")
                ),
                ChecklistTemplateItem(
                    name = "Travel Medical Insurance Policy",
                    description = "Minimum 30,000 EUR or equivalent medical cover",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("travel insurance", "insurance policy")
                )
            )

            "PAN Card Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Proof of Identity (Aadhaar / Voter ID / Passport)",
                    description = "Government photo ID",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "voter id", "passport")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Address (Electricity Bill / Bank Passbook / Aadhaar)",
                    description = "Residential address document",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "bank passbook", "aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Date of Birth (Birth Certificate / 10th Marksheet / Aadhaar)",
                    description = "Official certificate showing day, month, year of birth",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("birth certificate", "10th marksheet", "aadhaar")
                ),
                ChecklistTemplateItem(
                    name = "Recent Color Passport Size Photographs (2 copies)",
                    description = "Affixed on Form 49A",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                )
            )

            "Voter ID Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Proof of Age (Birth Certificate / 10th Marksheet / Aadhaar)",
                    description = "Verifying age 18 or above on qualifying date",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("birth certificate", "10th marksheet", "aadhaar", "pan card")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Ordinary Residence (Electricity / Water / Ration Card / Aadhaar)",
                    description = "Proving residence in electoral constituency",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "ration card", "water bill", "aadhaar")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photograph (1 copy)",
                    description = "Recent color photograph",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo")
                )
            )

            "Ayushman Bharat PM-JAY Card" -> listOf(
                ChecklistTemplateItem(
                    name = "Aadhaar Card of Beneficiary",
                    description = "Required for biometric or OTP eKYC verification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Ration Card (National Food Security Act)",
                    description = "Or family ID extract under SECC 2011",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("ration card", "food security card")
                ),
                ChecklistTemplateItem(
                    name = "Active Mobile Number",
                    description = "Linked with Aadhaar for OTP verification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("mobile number", "phone")
                )
            )

            "UPSC Civil Services Exam" -> listOf(
                ChecklistTemplateItem(
                    name = "Photo ID Proof (Aadhaar / PAN / Passport / Voter ID / Driving License)",
                    description = "Must match OTR registration details exactly",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "pan", "passport", "voter", "driving")
                ),
                ChecklistTemplateItem(
                    name = "10th Class (SSC) Marksheet & Passing Certificate",
                    description = "Official proof of Date of Birth for UPSC",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("10th", "ssc", "secondary", "matriculation", "birth certificate")
                ),
                ChecklistTemplateItem(
                    name = "12th Class (HSC) Marksheet",
                    description = "Higher Secondary academic record",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("12th", "hsc", "higher secondary")
                ),
                ChecklistTemplateItem(
                    name = "Graduation Degree Certificate & Final Marksheet",
                    description = "Bachelor's degree from recognized university",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("degree", "graduation", "bachelor", "convocation", "transcript")
                ),
                ChecklistTemplateItem(
                    name = "Category / EWS / OBC-NCL / PwBD Certificate",
                    description = "Issued in central govt format for reserved categories",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("caste", "ews", "obc", "sc", "st", "income", "disability")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photo & Scanned Signature",
                    description = "Recent photo (JPG) + signature scan in white ink box",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("photo", "signature", "sign")
                )
            )

            "JEE Main / Advanced Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Aadhaar Card / Government Photo ID",
                    description = "Identity verification for NTA exam centre",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "passport", "pan", "voter")
                ),
                ChecklistTemplateItem(
                    name = "10th Class (SSC) Marksheet / Passing Certificate",
                    description = "Verifies candidate's name, DOB & parent names",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("10th", "ssc", "secondary", "marksheet")
                ),
                ChecklistTemplateItem(
                    name = "12th Class (HSC) Marksheet / Admit Card",
                    description = "PCM qualifying marksheet or appearing school ID",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("12th", "hsc", "higher secondary", "admit card")
                ),
                ChecklistTemplateItem(
                    name = "Category / GEN-EWS / OBC-NCL / SC / ST Certificate",
                    description = "Applicable only if claiming reservation",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("caste", "ews", "obc", "category", "income")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photograph & Signature Scan",
                    description = "White background color photo + black-ink signature",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("photo", "signature", "sign")
                )
            )

            "NEET UG Application" -> listOf(
                ChecklistTemplateItem(
                    name = "Aadhaar Card / Valid Govt ID Proof",
                    description = "Identity proof used during NTA NEET registration",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "passport", "voter", "pan")
                ),
                ChecklistTemplateItem(
                    name = "10th Class Marksheet & Passing Certificate",
                    description = "Date of Birth & name proof",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("10th", "ssc", "secondary", "marksheet")
                ),
                ChecklistTemplateItem(
                    name = "12th Class (PCB) Marksheet / Code Document",
                    description = "Physics, Chemistry, Biology marks record",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("12th", "hsc", "higher secondary", "biology")
                ),
                ChecklistTemplateItem(
                    name = "Category / EWS / Domicile Certificate",
                    description = "State quota domicile & category verification",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("domicile", "caste", "ews", "obc", "category")
                ),
                ChecklistTemplateItem(
                    name = "Passport & Postcard (4x6) Photos + Thumb/Signature",
                    description = "White background photos & left/right thumb impression",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("photo", "postcard", "signature", "thumb")
                )
            )

            "HSC (12th Board) Documents" -> listOf(
                ChecklistTemplateItem(
                    name = "10th Class (SSC) Marksheet & Passing Certificate",
                    description = "Verified previous board passing certificate",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("10th", "ssc", "marksheet")
                ),
                ChecklistTemplateItem(
                    name = "11th Class Progress / Leaving / Transfer Certificate (LC/TC)",
                    description = "Required for board form & college admission",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("leaving", "transfer", "lc", "tc", "bonafide", "11th")
                ),
                ChecklistTemplateItem(
                    name = "Aadhaar Card of Student",
                    description = "APAAR / ABC ID & board identity verification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "apaar")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs (3 copies)",
                    description = "School uniform or formal light background photos",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("photo", "passport photo")
                ),
                ChecklistTemplateItem(
                    name = "Caste / Non-Creamy Layer / Income Certificate",
                    description = "For scholarship & fee waiver forms",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("caste", "income", "scholarship", "ews")
                )
            )

            "SSC (10th Board) Documents" -> listOf(
                ChecklistTemplateItem(
                    name = "Birth Certificate",
                    description = "Municipal/Gram Panchayat birth record for board register",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("birth", "janm")
                ),
                ChecklistTemplateItem(
                    name = "Aadhaar Card of Student",
                    description = "Mandatory for board exam hall ticket & UID verification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Previous School Leaving / Bonafide Certificate",
                    description = "9th class record / school registration proof",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("leaving", "bonafide", "tc", "9th", "school")
                ),
                ChecklistTemplateItem(
                    name = "Passport Size Photographs (2-3 copies)",
                    description = "Recent clear student photographs",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("photo", "passport photo")
                )
            )

            "Income Tax Return (ITR) Filing" -> listOf(
                ChecklistTemplateItem(
                    name = "PAN Card & Aadhaar Card (Linked)",
                    description = "Mandatory for e-filing & Aadhaar OTP e-verification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("pan", "aadhaar", "aadhar")
                ),
                ChecklistTemplateItem(
                    name = "Form 16 / Salary Slips",
                    description = "Issued by employer showing TDS deducted",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("form 16", "salary", "payslip", "tds")
                ),
                ChecklistTemplateItem(
                    name = "Bank Statements & Interest Certificates (AIS / Form 26AS)",
                    description = "All savings/FD accounts for financial year",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("bank statement", "26as", "ais", "tis", "passbook", "interest")
                ),
                ChecklistTemplateItem(
                    name = "Tax Saving Investment Proofs (80C / 80D / Insurance / LIC)",
                    description = "LIC premium, health insurance, PPF, ELSS receipts",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("insurance", "lic", "ppf", "80c", "80d", "elss", "investment")
                )
            )

            else -> listOf(
                ChecklistTemplateItem(
                    name = "Official Application Form",
                    description = "Duly completed and signed application form",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("application form", "form")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Identity (Aadhaar / Voter ID / Passport / PAN)",
                    description = "Government-issued photo identification",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("aadhaar", "aadhar", "pan card", "passport", "voter id")
                ),
                ChecklistTemplateItem(
                    name = "Proof of Residential Address",
                    description = "Recent utility bill, bank statement, or Aadhaar",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("electricity bill", "light bill", "water bill", "gas bill", "bank statement", "aadhaar")
                ),
                ChecklistTemplateItem(
                    name = "Relevant Supporting Certificate / Affidavit",
                    description = "Departmental requirement or notarized affidavit",
                    requirementType = RequirementType.OPTIONAL,
                    matchKeywords = listOf("certificate", "affidavit", "noc")
                ),
                ChecklistTemplateItem(
                    name = "Recent Passport Size Photographs",
                    description = "Clear color photographs against light background",
                    requirementType = RequirementType.MANDATORY,
                    matchKeywords = listOf("passport photo", "photo copy")
                )
            )
        }

        // 3. Build clean checklist items (unchecked by default until user clicks Analyze)
        val checklistItems = baseItems.map { template ->
            ChecklistItem(
                name = template.name,
                description = template.description,
                requirementType = template.requirementType,
                matchedDocument = null,
                isPresentInLibrary = false
            )
        }

        val queryTokens = userQuery.lowercase(Locale.ROOT).split(Regex("\\s+"))
        val hasGujarati = userQuery.any { it in '\u0A80'..'\u0AFF' } ||
                listOf("mara", "maru", "mate", "joie", "joiye", "che", "kagad", "kya", "dastavej", "aapo").any { queryTokens.contains(it) }

        val aiResponseText = if (hasGujarati) {
            "આ **$purpose** માટે સૂચક (indicative) દસ્તાવેજોની યાદી છે. નિયમો બદલાઈ શકે છે અને માત્ર આટલા જ દસ્તાવેજો જરૂરી છે એવો અમારો દાવો નથી — સત્તાવાર પોર્ટલ પર ચકાસીને હોમ સ્ક્રીન પર સેવ/પિન કરી શકો છો:"
        } else {
            "Here is an indicative reference checklist for **$purpose**. Requirements can change by portal/authority and Zenvora does not claim these are the only required documents — please verify on the official portal:"
        }

        ChecklistProposal(
            title = purpose,
            purpose = purpose,
            jurisdiction = "India (Indicative Reference Only)",
            items = checklistItems,
            suggestedFolderName = folderName,
            matchingDocumentsToCopy = checklistItems.mapNotNull { it.matchedDocument }.distinctBy { it.id },
            customAiResponseText = aiResponseText
        )
    }

    /**
     * Generates a custom checklist using Cloud AI (OpenRouter) grounded in
     * india_document_requirements.csv when configured/online, falling back cleanly offline.
     * Leaves items unchecked until user taps "Analyze Which Documents I Already Have".
     */
    suspend fun generateAiChecklist(purposeQuery: String): ChecklistProposal = withContext(dispatchers.default) {
        val trimmed = purposeQuery.trim()
        val baseline = generateChecklist(trimmed)

        if (!openRouterConfig.isConfigured || trimmed.isBlank()) {
            return@withContext baseline
        }

        try {
            val csvSnippet = IndiaDocumentKnowledgeBase.buildAiContextSnippet(context, trimmed)
            val systemPrompt = """
                You are an official Indian documentation advisor inside Zenvora.
                Given an application purpose, exam, or business registration goal, return an accurate checklist of required documents in JSON format:
                {
                  "title": "Short Clear Checklist Title",
                  "items": [
                    {
                      "name": "Document Name",
                      "description": "Practical condition or size spec",
                      "requirementType": "MANDATORY" or "OPTIONAL"
                    }
                  ]
                }
                CRITICAL RULES:
                1. Whenever an item uses a generic term like Address Proof, Age/DOB Proof, or Photo ID, ALWAYS add accepted examples in brackets, e.g. "Address Proof (Aadhaar / Electricity Bill / Water Bill / Rent Agreement / Bank Passbook)".
                2. Strictly include accurate official Indian portal rules (e.g. Aadhaar is NOT valid as DOB proof for Indian Passport).
                3. Keep 5 to 10 essential items. Return ONLY valid JSON.
                ${if (csvSnippet.isNotBlank()) "\nVERIFIED REFERENCE DATA FROM OFFICIAL PORTALS:\n$csvSnippet" else ""}
            """.trimIndent()

            val result = openRouterClient.chatCompletion(
                messages = listOf(
                    OpenRouterMessage(role = "system", content = systemPrompt),
                    OpenRouterMessage(role = "user", content = "Create document checklist for: $trimmed")
                ),
                temperature = 0.15,
                jsonMode = true
            )

            if (result is OpenRouterResult.Success) {
                val raw = result.data.content.trim()
                val start = raw.indexOf('{')
                val end = raw.lastIndexOf('}')
                if (start >= 0 && end > start) {
                    val json = JSONObject(raw.substring(start, end + 1))
                    val aiTitle = json.optString("title").takeIf { it.isNotBlank() } ?: baseline.title
                    val arr = json.optJSONArray("items")
                    if (arr != null && arr.length() >= 3) {
                        val items = mutableListOf<ChecklistItem>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val name = obj.optString("name").trim()
                            if (name.isBlank()) continue
                            val desc = obj.optString("description").trim()
                            val req = if (obj.optString("requirementType").uppercase() == "OPTIONAL") RequirementType.OPTIONAL else RequirementType.MANDATORY
                            items.add(
                                ChecklistItem(
                                    name = name,
                                    description = desc,
                                    requirementType = req,
                                    matchedDocument = null,
                                    isPresentInLibrary = false
                                )
                            )
                        }
                        if (items.isNotEmpty()) {
                            return@withContext ChecklistProposal(
                                title = aiTitle,
                                purpose = trimmed,
                                jurisdiction = "AI Generated (Official India Standards)",
                                items = items,
                                suggestedFolderName = aiTitle,
                                matchingDocumentsToCopy = emptyList()
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back safely to curated CSV/baseline template
        }

        baseline
    }

    /**
     * Scans the user's on-device document library (titles and OCR text)
     * to automatically identify which checklist documents the user already possesses.
     * Scoped strictly to the single checklist passed in.
     */
    suspend fun analyzeSavedChecklistAgainstVault(
        items: List<com.zenvora.app.data.ai.SavedChecklistItem>,
        preloadedDocs: List<DocumentEntity>? = null
    ): List<com.zenvora.app.data.ai.SavedChecklistItem> = withContext(dispatchers.io) {
        val docs = preloadedDocs ?: documentDao.getAllDocumentsSync()
        if (docs.isEmpty()) return@withContext items

        val foldersMap = try {
            folderDao.getAllFoldersSync().associateBy { it.id }
        } catch (_: Exception) {
            emptyMap()
        }

        val antiKeywords = listOf("tax invoice", "retail invoice", "play console", "console invoice", "amazon", "flipkart", "cash memo")

        items.map { item ->
            val keywords = buildSmartKeywordsForItem(item.name)
            var bestDoc: DocumentEntity? = null
            var bestScore = 0

            for (doc in docs) {
                val hayTitle = doc.displayName.lowercase(Locale.ROOT)
                val hayText = (doc.extractedText ?: "").lowercase(Locale.ROOT)

                val itemAsksBill = keywords.any { it.contains("bill") || it.contains("invoice") || it.contains("receipt") }
                if (!itemAsksBill && antiKeywords.any { hayTitle.contains(it) }) continue

                var score = 0
                for (kw in keywords) {
                    if (kw.length < 3) continue
                    if (hayTitle.contains(kw)) score += 10
                    if (hayText.contains(kw)) score += 8
                }

                // Require strict threshold >= 8 so generic words never auto-check wrong docs
                if (score > bestScore && score >= 8) {
                    bestScore = score
                    bestDoc = doc
                }
            }

            if (bestDoc != null) {
                val folderName = bestDoc.folderId?.let { foldersMap[it]?.name }
                val catName = bestDoc.categoryId
                    .replace('_', ' ')
                    .split(' ')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                    .ifBlank { "My Library" }
                val location = if (!folderName.isNullOrBlank()) {
                    "Folder: $folderName"
                } else {
                    "Category: $catName"
                }
                item.copy(
                    isPresent = true,
                    documentId = bestDoc.id,
                    documentName = bestDoc.displayName,
                    documentLocation = location
                )
            } else {
                item.copy(
                    isPresent = false,
                    documentId = null,
                    documentName = null,
                    documentLocation = null
                )
            }
        }
    }

    private fun buildSmartKeywordsForItem(itemName: String): List<String> {
        val lower = itemName.lowercase(Locale.ROOT)
        val keys = mutableSetOf<String>()

        when {
            lower.contains("aadhaar") || lower.contains("aadhar") ->
                keys.addAll(listOf("aadhaar", "aadhar", "uidai"))
            lower.contains("pan") ->
                keys.addAll(listOf("pan card", "pan_", "permanent account", "income tax department"))
            lower.contains("passport") && !lower.contains("photo") ->
                keys.addAll(listOf("passport", "republic of india"))
            lower.contains("driving") || lower.contains("licence") || lower.contains("license") ->
                keys.addAll(listOf("driving", "licence", "license", "rto", "dl_"))
            lower.contains("voter") || lower.contains("election") ->
                keys.addAll(listOf("voter", "election", "epic"))
            lower.contains("10th") || lower.contains("ssc") ->
                keys.addAll(listOf("10th", "ssc", "secondary", "matriculation"))
            lower.contains("12th") || lower.contains("hsc") ->
                keys.addAll(listOf("12th", "hsc", "higher secondary"))
            lower.contains("degree") || lower.contains("graduation") ->
                keys.addAll(listOf("degree", "graduation", "bachelor", "convocation", "transcript"))
            lower.contains("marksheet") ->
                keys.addAll(listOf("marksheet", "grade", "statement of marks"))
            lower.contains("birth") ->
                keys.addAll(listOf("birth", "janm"))
            lower.contains("leaving") || lower.contains("transfer") || lower.contains("lc") ->
                keys.addAll(listOf("leaving", "transfer", "bonafide", "lc"))
            lower.contains("photo") ->
                keys.addAll(listOf("photo", "portrait", "passport photo"))
            lower.contains("signature") ->
                keys.addAll(listOf("signature", "specimen signature"))
            lower.contains("caste") || lower.contains("ews") || lower.contains("obc") || lower.contains("domicile") ->
                keys.addAll(listOf("caste", "ews", "obc", "domicile", "non creamy"))
            lower.contains("income") ->
                keys.addAll(listOf("income certificate", "salary", "form 16", "itr"))
            lower.contains("gst") ->
                keys.addAll(listOf("gst", "gstin", "goods and services"))
            lower.contains("msme") || lower.contains("udyam") ->
                keys.addAll(listOf("msme", "udyam", "udhyam"))
            lower.contains("bank") || lower.contains("passbook") ->
                keys.addAll(listOf("bank statement", "passbook", "cancelled cheque", "ifsc"))
            lower.contains("electricity") || lower.contains("utility") || lower.contains("address") ->
                keys.addAll(listOf("electricity", "light bill", "water bill", "gas bill", "rent agreement"))
            lower.contains("insurance") || lower.contains("lic") ->
                keys.addAll(listOf("insurance", "policy", "lic"))
            lower.contains("puc") ->
                keys.addAll(listOf("puc", "pollution", "emission"))
        }

        // Tokenize only specific domain nouns (>= 5 chars), strictly excluding generic words
        val stopWords = setOf(
            "proof", "copy", "copies", "valid", "recent", "official", "certificate", "card",
            "document", "documents", "class", "size", "must", "with", "from", "india", "indian",
            "name", "names", "date", "birth", "number", "numbers", "present", "permanent",
            "address", "identity", "original", "attested", "self", "portal", "online",
            "application", "form", "required", "conditional", "optional", "mandatory",
            "candidate", "applicant", "details", "account", "statement", "showing", "issued",
            "authority", "department", "state", "central", "government", "photo"
        )
        lower.split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 5 && it !in stopWords && !(lower.contains("passport") && lower.contains("photo") && it == "passport") }
            .forEach { keys.add(it) }

        return keys.toList()
    }

    /**
     * Creates a new folder (or uses existing) and COPIES (never moves/deletes) matching documents.
     * STRICT SAFETY: Only invoked after explicit user confirmation!
     */
    suspend fun createFolderAndCopyDocuments(
        folderName: String,
        documentIdsToCopy: List<String>
    ): FolderCopyResult = withContext(dispatchers.io) {
        try {
            // 1. Find or Create Folder
            var existingFolder = folderDao.getFolderByName(folderName)
            val folderId = if (existingFolder != null) {
                existingFolder.id
            } else {
                val newId = UUID.randomUUID().toString()
                val newFolder = FolderEntity(
                    id = newId,
                    name = folderName,
                    colorHex = "#2563EB",
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                folderDao.insertFolder(newFolder)
                newId
            }

            // 2. Fetch original documents
            val originalDocs = documentDao.getDocumentsByIds(documentIdsToCopy)
            var copiedCount = 0

            for (orig in originalDocs) {
                // Ensure physical file exists and copy it safely to avoid sharing physical file mutation
                val origFile = orig.localCopyPath?.let { File(it) }
                val targetFileName = "Copy_${System.currentTimeMillis() % 10000}_${orig.displayName}"
                val targetFile = File(storageManager.documentsDir, targetFileName)

                if (origFile != null && origFile.exists()) {
                    origFile.inputStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                val newDocId = UUID.randomUUID().toString()
                val copiedDocEntity = orig.copy(
                    id = newDocId,
                    displayName = orig.displayName,
                    folderId = folderId,
                    localCopyPath = targetFile.absolutePath,
                    uriString = Uri.fromFile(targetFile).toString(),
                    isFavorite = false,
                    createdAt = System.currentTimeMillis(),
                    modifiedAt = System.currentTimeMillis()
                )

                documentDao.insertDocument(copiedDocEntity)
                copiedCount++
            }

            FolderCopyResult(
                success = true,
                folderId = folderId,
                folderName = folderName,
                copiedDocumentCount = copiedCount,
                message = "Successfully created folder “$folderName” and copied $copiedCount document(s). Original files were preserved."
            )
        } catch (e: Exception) {
            FolderCopyResult(
                success = false,
                folderId = "",
                folderName = folderName,
                copiedDocumentCount = 0,
                message = "Failed to copy documents: ${e.message}"
            )
        }
    }

    private fun filterDocsByPerson(docs: List<DocumentEntity>, query: String): List<DocumentEntity> {
        if (query.isBlank()) return docs
        val q = query.lowercase(Locale.ROOT)
        val isPapaQuery = q.contains("papa") || q.contains("father") || q.contains("dad") || q.contains("પપ્પા") || q.contains("પિતા")
        val isMummyQuery = q.contains("mummy") || q.contains("mother") || q.contains("anjuben") || q.contains("mom") || q.contains("મમ્મી") || q.contains("માતા")
        val isSisterQuery = q.contains("sister") || q.contains("shailja") || q.contains("બેન") || q.contains("બહેન")

        if (isPapaQuery) {
            val papaDocs = docs.filter { doc ->
                val name = doc.displayName.lowercase(Locale.ROOT)
                val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
                name.contains("papa") || name.contains("father") || folder.contains("papa")
            }
            if (papaDocs.isNotEmpty()) return papaDocs
        }

        if (isMummyQuery) {
            val mummyDocs = docs.filter { doc ->
                val name = doc.displayName.lowercase(Locale.ROOT)
                val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
                name.contains("anjuben") || name.contains("mummy") || name.contains("mother") || folder.contains("mummy")
            }
            if (mummyDocs.isNotEmpty()) return mummyDocs
        }

        if (isSisterQuery) {
            val sisterDocs = docs.filter { doc ->
                val name = doc.displayName.lowercase(Locale.ROOT)
                val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
                name.contains("shailja") || name.contains("sister") || folder.contains("shailja")
            }
            if (sisterDocs.isNotEmpty()) return sisterDocs
        }

        // For personal queries, exclude other family members (Papa, Anjuben, Shailja)
        val familyKeywords = listOf("papa", "father", "anjuben", "mummy", "mother", "shailja", "sister")
        val myDocs = docs.filter { doc ->
            val name = doc.displayName.lowercase(Locale.ROOT)
            val folder = (doc.folderId ?: "").lowercase(Locale.ROOT)
            familyKeywords.none { name.contains(it) || folder.contains(it) }
        }

        return if (myDocs.isNotEmpty()) myDocs else docs
    }

    private data class ChecklistTemplateItem(
        val name: String,
        val description: String,
        val requirementType: RequirementType,
        val matchKeywords: List<String>,
        val antiKeywords: List<String> = listOf("invoice", "retail", "workshop", "play console", "console invoice", "tax invoice", "receipt", "cash memo", "amazon", "flipkart")
    )
}
