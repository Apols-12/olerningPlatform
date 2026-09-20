package com.apols.services

import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.geom.PageSize
import java.io.ByteArrayOutputStream
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.borders.DottedBorder
import com.itextpdf.layout.borders.SolidBorder
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.properties.BorderRadius
import com.itextpdf.layout.properties.TextAlignment
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import java.awt.Color
import java.util.UUID


class CertificateService {

    fun generateCertificatePdf(
        userName: String,
        courseTitle: String,
        completionDate: String,
        certificateId: String
    ): ByteArray {
        val byteArrayOutputStream = ByteArrayOutputStream()
        val pdfWriter = PdfWriter(byteArrayOutputStream)
        val pdfDocument = PdfDocument(pdfWriter)
        val document = Document(pdfDocument, PageSize.A4.rotate())
            .setBackgroundColor(DeviceRgb(249, 250, 252))
            .setBorder(SolidBorder(DeviceRgb(59, 130, 246), 15f))
            .setBorderRadius(BorderRadius(10f))

        // Set document properties
        pdfDocument.documentInfo.title = "Certificate of Completion - $courseTitle"
        pdfDocument.documentInfo.author = "Kotlin Learning App"

        // Add content with enhanced styling
        document.add(createHeader())
        document.add(createTitle())
        document.add(createRecipientText(userName))
        document.add(createCourseText(courseTitle))
        document.add(createCompletionText(completionDate))
        document.add(createCertificateIdText(certificateId))
        document.add(createSignatureSection(certificateId))
        document.close()

        return byteArrayOutputStream.toByteArray()
    }

    private fun createHeader(): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(22f)
            .setBold()
            .setFontColor(DeviceRgb(59, 130, 246)) // Blue color
            .add("KOTLIN LEARNING ACADEMY")
            .setMarginBottom(25f)
    }

    private fun createTitle(): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(28f)
            .setBold()
            .setFontColor(DeviceRgb(31, 41, 55)) // Dark gray
            .add("CERTIFICATE OF COMPLETION")
            .setMarginBottom(35f)
    }

    private fun createRecipientText(userName: String): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(18f)
            .setFontColor(DeviceRgb(75, 85, 99)) // Medium gray
            .add("This certifies that $userName")
            .setMarginBottom(10f)
    }

    private fun createCourseText(courseTitle: String): Paragraph {
        val nameParagraph = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(26f)
            .setBold()
            .setFontColor(DeviceRgb(59, 130, 246)) // Blue color
            .setMarginBottom(20f)

        val courseText = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(18f)
            .setFontColor(DeviceRgb(75, 85, 99))
            .add("has successfully completed the course")
            .setMarginBottom(15f)

        val courseTitlePara = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(22f)
            .setBold()
            .setFontColor(DeviceRgb(31, 41, 55))
            .add("\"$courseTitle\"")
            .setMarginBottom(25f)

        return Paragraph()
            .add(nameParagraph)
            .add(courseText)
            .add(courseTitlePara)
    }

    private fun createCompletionText(completionDate: String): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(16f)
            .setFontColor(DeviceRgb(107, 114, 128)) // Light gray
            .add("Completed on $completionDate")
            .setMarginBottom(35f)
    }

    private fun createCertificateIdText(certificateId: String): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(12f)
            .setFontColor(DeviceRgb(156, 163, 175)) // Lighter gray
            .add("Certificate ID: $certificateId")
            .setMarginBottom(40f)
    }

    private fun createSignatureSection(certificateId: String): Paragraph {
        val signature = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(14f)
            .add("We provide this ID (certificate ID) which can be used to verify the validity of the certificate")
            .setMarginBottom(8f)
            .setItalic()

        val verification = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(7f)
            .add("Verify the certificate at: https://klearning.com/verify/certificate/$certificateId")
            .setItalic()
        return Paragraph()
            .add(signature)
            .add(verification)
    }

    // Alternative method with decorative background elements
    fun generateCertificatePdfWithDesign(
        userName: String,
        courseTitle: String,
        completionDate: String,
        certificateId: String
    ): ByteArray {
        val byteArrayOutputStream = ByteArrayOutputStream()
        val pdfWriter = PdfWriter(byteArrayOutputStream)
        val pdfDocument = PdfDocument(pdfWriter)
        val document = Document(pdfDocument, PageSize.A4.rotate())
            .setBackgroundColor(DeviceRgb(37, 177, 37))
            .setBorderLeft(DottedBorder(DeviceRgb(23, 23, 238), 20f))
            .setBorderRight(DottedBorder(DeviceRgb(23, 23, 238), 20f))
            .setBorderTop(DottedBorder(DeviceRgb(23, 23, 238), 20f))
            .setBorderBottom(DottedBorder(DeviceRgb(23, 23, 238), 20f))
            .setBorderRadius(BorderRadius(10f))

        pdfDocument.documentInfo.title = "Certificate of Completion - $courseTitle"
        pdfDocument.documentInfo.author = "Kotlin Learning App"

        // Add decorative elements
//        addDecorativeElements(document)

        // Add content
        document.add(createStyledTitle())
        document.add(createStyledRecipient())
        document.add(createName(userName))
        document.add(createStyledCourse(courseTitle))
        document.add(createStyledCompletion(completionDate))
        document.add(createStyledCertificateId(certificateId))
        document.add(createStyledSignature(certificateId))

        document.close()

        return byteArrayOutputStream.toByteArray()
    }

    private fun createStyledTitle(): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(32f)
            .setBold()
            .setFontColor(DeviceRgb(31, 41, 55))
            .add("CERTIFICATE OF ACHIEVEMENT")
            .setMarginTop(40f)
            .setMarginBottom(20f)
    }

    private fun createStyledRecipient(): Paragraph {
        val text = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(16f)
            .setFontColor(DeviceRgb(75, 85, 99))
            .add("THIS CERTIFIES THAT")
            .setMarginBottom(10f)


        return Paragraph()
            .add(text)
            .setTextAlignment(TextAlignment.CENTER)
    }

    private fun createName(userName: String): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(30f)
            .setBold()
            .setFontColor(DeviceRgb(139, 92, 246))
            .add(userName.uppercase())
            .setItalic()
            .setUnderline()
            .setMarginBottom(30f)
    }

    private fun createStyledCourse(courseTitle: String): Paragraph {
        val text = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(16f)
            .setFontColor(DeviceRgb(75, 85, 99))
            .add("Has successfully completed the course")
            .add("  ")
            .setMarginBottom(10f)

        val course = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(22f)
            .setBold()
            .setFontColor(DeviceRgb(31, 41, 55))
            .add("\"$courseTitle\"")
            .setMarginBottom(10f)

        val additional = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(16f)
            .setFontColor(DeviceRgb(75, 85, 99))
            .add("demonstrating exceptional skill and dedication in mastering this course and software development principles")
            .add("and completed all the necessary requirement. ")
            .setMarginBottom(20f)

        return Paragraph()
            .add(text)
            .add(course)
            .add(", ")
            .add(additional)
//            .setTextAlignment(TextAlignment.CENTER)
    }

    private fun createStyledCompletion(completionDate: String): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(14f)
            .setFontColor(DeviceRgb(107, 114, 128))
            .add("Date of Completion: $completionDate")
            .setMarginBottom(20f)
    }

    private fun createStyledCertificateId(certificateId: String): Paragraph {
        return Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(11f)
            .setFontColor(DeviceRgb(156, 163, 175))
            .add("Verification ID: $certificateId")
            .setMarginBottom(20f)
    }

    private fun createStyledSignature(certificateId: String): Paragraph {
        val signature = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(14f)
            .add("We provide this ID (Verification ID) which can be used to verify the validity of the certificate")
            .setMarginBottom(8f)
            .setItalic()

        val verification = Paragraph()
            .setTextAlignment(TextAlignment.CENTER)
            .setFontSize(7f)
            .add("Verify the certificate at: https://klearning.com/verify/certificate/$certificateId")
            .setItalic()
        return Paragraph()
            .add(signature)
            .add(verification)
            .setTextAlignment(TextAlignment.CENTER)
    }


    fun generateCertificate(
        userName: String,
        courseTitle: String,
        completionDate: String,
        certificateId: String
    ): ByteArray {
        val document = PDDocument()
        try {
            val page = PDPage(PDRectangle(PDRectangle.A4.height, PDRectangle.A4.height - PDRectangle.A4.height / 4))
            document.addPage(page)

            val contentStream = PDPageContentStream(document, page)

            // Set up certificate design
            drawCertificateBackground(contentStream, page)
            drawCertificateBorder(contentStream, page)
            drawCertificateHeader(contentStream, page)
            drawCertificateContent(contentStream, page, userName, courseTitle, completionDate)
            drawCertificateFooter(contentStream, page, certificateId)

            contentStream.close()

            val outputStream = ByteArrayOutputStream()
            document.save(outputStream)
            return outputStream.toByteArray()
        } finally {
            document.close()
        }
    }

    private fun drawCertificateBackground(contentStream: PDPageContentStream, page: PDPage) {
        // Draw background color (light blue)
        contentStream.setNonStrokingColor(Color(24, 193, 55))
        contentStream.addRect(0f, 0f, page.mediaBox.width, page.mediaBox.height)
        contentStream.fill()

        // Draw decorative elements
        contentStream.setNonStrokingColor(Color(174, 13, 255))

        // Top left decorative circle
        contentStream.addRect(50f, page.mediaBox.height - 130f, 80f, 80f)
        contentStream.fill()

        // Bottom right decorative circle
        contentStream.addRect(page.mediaBox.width - 130f, 50f, 80f, 80f)
        contentStream.fill()

        // Background pattern (subtle dots)
        contentStream.setNonStrokingColor(Color(20, 230, 245))
        for (i in 0 until 20) {
            for (j in 0 until 28) {
                val x = 50f + i * 40f
                val y = 50f + j * 40f
                contentStream.addRect(x, y, 2f, 2f)
                contentStream.fill()
            }
        }
    }

    private fun drawCertificateBorder(contentStream: PDPageContentStream, page: PDPage) {
        // Outer border
        contentStream.setStrokingColor(Color(70, 130, 180)) // Steel blue
        contentStream.setLineWidth(8f)
        contentStream.addRect(40f, 40f, page.mediaBox.width - 80f, page.mediaBox.height - 80f)
        contentStream.stroke()

        // Inner border
        contentStream.setStrokingColor(Color(100, 149, 237)) // Cornflower blue
        contentStream.setLineWidth(3f)
        contentStream.addRect(60f, 60f, page.mediaBox.width - 120f, page.mediaBox.height - 120f)
        contentStream.stroke()

        // Decorative corner elements
        contentStream.setStrokingColor(Color(70, 130, 180))
        contentStream.setLineWidth(2f)

        // Top left corner
        contentStream.moveTo(40f, page.mediaBox.height - 100f)
        contentStream.lineTo(100f, page.mediaBox.height - 40f)
        contentStream.stroke()

        // Top right corner
        contentStream.moveTo(page.mediaBox.width - 40f, page.mediaBox.height - 100f)
        contentStream.lineTo(page.mediaBox.width - 100f, page.mediaBox.height - 40f)
        contentStream.stroke()

        // Bottom left corner
        contentStream.moveTo(40f, 100f)
        contentStream.lineTo(100f, 40f)
        contentStream.stroke()

        // Bottom right corner
        contentStream.moveTo(page.mediaBox.width - 40f, 100f)
        contentStream.lineTo(page.mediaBox.width - 100f, 40f)
        contentStream.stroke()
    }

    private fun drawCertificateHeader(contentStream: PDPageContentStream, page: PDPage) {
        // Title
        contentStream.setNonStrokingColor(Color(25, 25, 112)) // Midnight blue
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 36f)
        val titleWidth = PDType1Font.HELVETICA_BOLD.getStringWidth("CERTIFICATE OF ACHIEVEMENT") / 1000f * 36f
        contentStream.newLineAtOffset((page.mediaBox.width - titleWidth) / 2f, page.mediaBox.height - 150f)
        contentStream.showText("CERTIFICATE OF ACHIEVEMENT")
        contentStream.endText()

        // Subtitle
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_OBLIQUE, 16f)
        val subtitleWidth = PDType1Font.HELVETICA_OBLIQUE.getStringWidth("THIS CERTIFIES THAT") / 1000f * 16f
        contentStream.newLineAtOffset((page.mediaBox.width - subtitleWidth) / 2f, page.mediaBox.height - 200f)
        contentStream.showText("THIS CERTIFIES THAT")
        contentStream.endText()
    }

    private fun drawCertificateContent(
        contentStream: PDPageContentStream,
        page: PDPage,
        userName: String,
        courseTitle: String,
        completionDate: String
    ) {
        val centerX = page.mediaBox.width / 2f

        // Student Name
        contentStream.setNonStrokingColor(Color(0, 0, 139)) // Dark blue
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 28f)
        val nameWidth = PDType1Font.HELVETICA_BOLD.getStringWidth(userName.uppercase()) / 1000f * 28f
        contentStream.newLineAtOffset(centerX - nameWidth / 2f, page.mediaBox.height - 280f)
        contentStream.showText(userName.uppercase())
        contentStream.endText()

        // "has successfully completed"
        contentStream.setNonStrokingColor(Color(0, 0, 0))
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 14f)
        val completedText = "Has successfully completed the course"
        val completedWidth = PDType1Font.HELVETICA.getStringWidth(completedText) / 1000f * 14f
        contentStream.newLineAtOffset(centerX - completedWidth / 2f, page.mediaBox.height - 320f)
        contentStream.showText(completedText)
        contentStream.endText()

        // Course Title
        contentStream.setNonStrokingColor(Color(0, 0, 139))
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_BOLD_OBLIQUE, 20f)
        val courseWidth = PDType1Font.HELVETICA_BOLD_OBLIQUE.getStringWidth(courseTitle) / 1000f * 20f
        contentStream.newLineAtOffset(centerX - courseWidth / 2f, page.mediaBox.height - 360f)
        contentStream.showText(courseTitle)
        contentStream.endText()

        contentStream.setNonStrokingColor(Color(0, 0, 0))
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 14f)
        val content = "Demonstrating exceptional skill and dedication in mastering this course"
        val durationWidth = PDType1Font.HELVETICA.getStringWidth(content) / 1000f * 14f
        contentStream.newLineAtOffset(centerX - durationWidth / 2f, page.mediaBox.height - 390f)
        contentStream.showText(content)
        contentStream.endText()

        contentStream.setNonStrokingColor(Color(0, 0, 0))
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 14f)
        val adContent = "and software development principles and completed all the necessary requirement."
        val adWidth = PDType1Font.HELVETICA.getStringWidth(adContent) / 1000f * 14f
        contentStream.newLineAtOffset(centerX - adWidth / 2f, page.mediaBox.height - 420f)
        contentStream.showText(adContent)
        contentStream.endText()


        // Completion Date
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 12f)
        val dateText = "Completed on: ${completionDate.substring(0, 10)}"
        val dateWidth = PDType1Font.HELVETICA.getStringWidth(dateText) / 1000f * 12f
        contentStream.newLineAtOffset(centerX - dateWidth / 2f, page.mediaBox.height - 450f)
        contentStream.showText(dateText)
        contentStream.endText()

        // Instructor
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 12f)
        val instructorText = "Instructor: Kotlin Learning Team"
        val instructorWidth = PDType1Font.HELVETICA.getStringWidth(instructorText) / 1000f * 12f
        contentStream.newLineAtOffset(centerX - instructorWidth / 2f, page.mediaBox.height - 480f)
        contentStream.showText(instructorText)
        contentStream.endText()
    }

    private fun drawCertificateFooter(
        contentStream: PDPageContentStream,
        page: PDPage,
        certificateId: String
    ) {
        val centerX = page.mediaBox.width / 2f

        // Signature label
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 10f)
        val signatureText = "Provided to you by Kotlin Learning Academy"
        val signatureWidth = PDType1Font.HELVETICA.getStringWidth(signatureText) / 1000f * 10f
        contentStream.newLineAtOffset(centerX - signatureWidth / 2f, 130f)
        contentStream.showText(signatureText)
        contentStream.endText()

        // Certificate ID
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_OBLIQUE, 9f)
        val idText = "Certificate ID: $certificateId"
        val idWidth = PDType1Font.HELVETICA_OBLIQUE.getStringWidth(idText) / 1000f * 9f
        contentStream.newLineAtOffset(centerX - idWidth / 2f, 100f)
        contentStream.showText(idText)
        contentStream.endText()

        // Verification note
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 8f)
        val verifyText = "This certificate can be verified at: https://kotlinlearning.com/verify"
        val verifyWidth = PDType1Font.HELVETICA.getStringWidth(verifyText) / 1000f * 8f
        contentStream.newLineAtOffset(centerX - verifyWidth / 2f, 80f)
        contentStream.showText(verifyText)
        contentStream.endText()
    }



    fun generateCertificateId(): String {
        return "KLC-${UUID.randomUUID().toString().substring(0, 8).uppercase()}-${System.currentTimeMillis().toString().takeLast(4)}"
    }
}
