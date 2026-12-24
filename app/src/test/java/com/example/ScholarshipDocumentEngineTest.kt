package com.example

import com.example.scholarship.BacMode
import com.example.scholarship.Custodian
import com.example.scholarship.JobType
import com.example.scholarship.ParentsStatus
import com.example.scholarship.ScholarshipContentData
import com.example.scholarship.ScholarshipDocumentEngine
import com.example.scholarship.ScholarshipWizardState
import com.example.scholarship.StudentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScholarshipDocumentEngineTest {

    @Test
    fun baseBundleUsesAutreDocumentOrRecoursFilename() {
        val newBundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(studentType = StudentType.NEW, bacMode = BacMode.REGULAR)
        )
        assertEquals("Autre_document.pdf", newBundles.first().pdfFileName)

        val appealBundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(studentType = StudentType.APPEAL)
        )
        assertEquals("Document_corrige_Recours.pdf", appealBundles.first().pdfFileName)
    }

    @Test
    fun mesrsParentEmitsOnlyOneSharedAttestationWhenBothAlive() {
        val bundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(
                parentsStatus = ParentsStatus.BOTH_ALIVE,
                fatherJob = JobType.MERCHANT,
                motherJob = JobType.MESRS
            )
        )
        val fileNames = bundles.map { it.pdfFileName }
        assertTrue(fileNames.contains("Attestation_de_travail_de_l_un_des_parents.pdf"))
        assertFalse(fileNames.any { it.contains("C20") })
        assertEquals(2, fileNames.size)
    }

    @Test
    fun divorcedEmitsJudgmentAndCustodianOnly() {
        val motherCustody = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(
                parentsStatus = ParentsStatus.DIVORCED,
                custodian = Custodian.MOTHER,
                fatherJob = JobType.SALARIED,
                motherJob = JobType.RETIRED
            )
        ).map { it.pdfFileName }

        assertTrue(motherCustody.contains("Copie_de_jugement.pdf"))
        assertTrue(motherCustody.contains("Extrait_releve_revenus_annuel_CNR_de_la_mere.pdf"))
        assertFalse(motherCustody.any { it.contains("du_pere") })
    }

    @Test
    fun marriedStudentSpouseEmitsMarriageAndInscriptionCert() {
        val bundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(
                married = true,
                spouseJob = JobType.STUDENT
            )
        ).map { it.pdfFileName }

        assertTrue(bundles.contains("Acte_de_mariage.pdf"))
        assertTrue(bundles.contains("Certificat_inscription_du_conjoint.pdf"))
        assertFalse(bundles.any { it.contains("du_pere") || it.contains("de_la_mere") })
    }

    @Test
    fun farmerAndAbroadBundlesMatchExactNames() {
        val bundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(
                parentsStatus = ParentsStatus.BOTH_ALIVE,
                fatherJob = JobType.FARMER,
                motherJob = JobType.ABROAD
            )
        ).map { it.pdfFileName }

        assertTrue(bundles.contains("Attestation_de_revenus_fellah_du_pere.pdf"))
        assertTrue(bundles.contains("Extrait_de_role_du_pere.pdf"))
        assertTrue(bundles.contains("Declaration_revenus_etranger_de_la_mere.pdf"))
    }

    @Test
    fun over28AndFreeBacPriorUniRegRulesApply() {
        val state = ScholarshipWizardState(
            studentType = StudentType.NEW,
            bacMode = BacMode.FREE,
            priorUniReg = true,
            over28 = true,
            hasIncomeOrAnem = true,
            bornAbroad = true
        )
        val baseIds = ScholarshipDocumentEngine.buildBundles(state).first().items.map { it.id }
        assertTrue(baseIds.contains("cnas_free"))
        assertTrue(baseIds.contains("casnos_free"))
        assertTrue(baseIds.contains("bourse_stop"))
        assertTrue(baseIds.contains("student_nonwork"))
        assertTrue(baseIds.contains("nationality"))

        val alerts = ScholarshipDocumentEngine.buildAlerts(state)
        assertEquals(2, alerts.size)
        assertTrue(alerts.any { it.isDanger })
        assertTrue(alerts.any { !it.isDanger })
    }

    @Test
    fun birthDateAutoDetectionAndGuideAllowlist() {
        assertEquals(true, ScholarshipDocumentEngine.isStudentOver28("1990-01-15"))
        assertEquals(false, ScholarshipDocumentEngine.isStudentOver28("2006-05-10"))
        assertEquals(true, ScholarshipDocumentEngine.isStudentOver28("15/01/1990"))
        assertEquals(9, ScholarshipContentData.GUIDE_9_STEPS.size)
        assertEquals(10, ScholarshipContentData.FAQ_ITEMS.size)
        assertTrue(ScholarshipContentData.ALLOWED_OFFICIAL_URLS.all { it.startsWith("https://") })
    }

    @Test
    fun dynamicStepCountsAndStageCompatibility() {
        assertEquals(4, ScholarshipWizardState(married = false, parentsStatus = ParentsStatus.BOTH_ALIVE).totalSteps)
        assertEquals(3, ScholarshipWizardState(married = true).totalSteps)
        assertEquals(3, ScholarshipWizardState(married = false, parentsStatus = ParentsStatus.BOTH_DECEASED).totalSteps)
        assertEquals(45, ScholarshipDocumentEngine.MAX_TOTAL_PAGES)
        assertEquals("Documents_supplementaires.pdf", ScholarshipDocumentEngine.extraDocsBundle().pdfFileName)
        assertFalse(ScholarshipDocumentEngine.extraDocsBundle().required)
        assertEquals(com.example.scholarship.ScholarshipStage.BUILDER, com.example.scholarship.ScholarshipStage.fromCode("checklist"))
        assertEquals(com.example.scholarship.ScholarshipStage.DONE, com.example.scholarship.ScholarshipStage.fromCode("ready"))
        assertEquals(com.example.scholarship.ScholarshipStage.FAQ, com.example.scholarship.ScholarshipStage.fromCode("faq"))
        assertEquals(com.example.scholarship.ScholarshipStage.GUIDE, com.example.scholarship.ScholarshipStage.fromCode("guide"))
    }

    @Test
    fun exactRequiredVsOptionalFlagsForAllModesAndJobs() {
        val returningBase = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(studentType = StudentType.RETURNING)
        ).first().items.associate { it.id to it.required }
        assertEquals(true, returningBase["enrol_cert"])
        assertEquals(true, returningBase["prev_success"])
        assertEquals(false, returningBase["ccp"])
        assertEquals(false, returningBase["bac_notes"])

        val transferBase = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(studentType = StudentType.TRANSFER)
        ).first().items.associate { it.id to it.required }
        assertEquals(true, transferBase["ccp"])
        assertEquals(true, transferBase["enrol_cert"])
        assertEquals(true, transferBase["transfer_req"])
        assertEquals(false, transferBase["bac_notes"])

        val appealBase = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(studentType = StudentType.APPEAL)
        ).first().items.associate { it.id to it.required }
        assertEquals(true, appealBase["appeal_reason"])
        assertEquals(false, appealBase["ccp"])
        assertEquals(false, appealBase["bac_notes"])

        val merchantBundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(
                parentsStatus = ParentsStatus.FATHER_DECEASED,
                motherJob = JobType.MERCHANT
            )
        ).associate { it.pdfFileName to it.required }
        assertEquals(true, merchantBundles["Attestation_de_revenus_de_la_mere_C20.pdf"])
        assertEquals(true, merchantBundles["Extrait_de_role_de_la_mere.pdf"])
        assertEquals(false, merchantBundles["Registre_commerce_ou_artisan_de_la_mere.pdf"])

        val unemployedBundles = ScholarshipDocumentEngine.buildBundles(
            ScholarshipWizardState(
                parentsStatus = ParentsStatus.MOTHER_DECEASED,
                fatherJob = JobType.UNEMPLOYED
            )
        ).associate { it.pdfFileName to it.required }
        assertEquals(true, unemployedBundles["Attestation_non_activite_du_pere.pdf"])
        assertEquals(false, unemployedBundles["Attestation_non_affiliation_du_pere.pdf"])
    }
}
