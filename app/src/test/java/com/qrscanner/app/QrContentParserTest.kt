package com.qrscanner.app

import com.qrscanner.app.model.QrContentParser
import com.qrscanner.app.model.QrContentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrContentParserTest {

    @Test
    fun parsesUrlWithAndWithoutScheme() {
        val https = QrContentParser.parse("https://example.com/hello")
        assertEquals(QrContentType.URL, https.type)
        assertEquals("https://example.com/hello", https.url)
        assertEquals("example.com", https.displayTitle)

        val www = QrContentParser.parse("www.google.com")
        assertEquals(QrContentType.URL, www.type)
        assertEquals("https://www.google.com", www.url)
    }

    @Test
    fun parsesWifiWithEscapedCharacters() {
        val wifiPayload = QrContentParser.buildWifiPayload("Cafe;Dhaka", "pass:word\\123", "WPA", hidden = true)
        val parsed = QrContentParser.parse(wifiPayload)
        assertEquals(QrContentType.WIFI, parsed.type)
        assertNotNull(parsed.wifi)
        assertEquals("Cafe;Dhaka", parsed.wifi?.ssid)
        assertEquals("pass:word\\123", parsed.wifi?.password)
        assertEquals("WPA", parsed.wifi?.security)
        assertTrue(parsed.wifi?.hidden == true)
    }

    @Test
    fun parsesPhoneSmsEmailGeoVCard() {
        val phone = QrContentParser.parse("tel:+8801711000000")
        assertEquals(QrContentType.PHONE, phone.type)
        assertEquals("+8801711000000", phone.phoneNumber)

        val sms = QrContentParser.parse("SMSTO:01711000000:Assalamu Alaikum")
        assertEquals(QrContentType.SMS, sms.type)
        assertEquals("01711000000", sms.sms?.number)
        assertEquals("Assalamu Alaikum", sms.sms?.message)

        val emailPayload = QrContentParser.buildEmailPayload("test@example.com", "Hello World", "Line one")
        val email = QrContentParser.parse(emailPayload)
        assertEquals(QrContentType.EMAIL, email.type)
        assertEquals("test@example.com", email.email?.address)
        assertEquals("Hello World", email.email?.subject)
        assertEquals("Line one", email.email?.body)

        val geo = QrContentParser.parse("geo:23.8103,90.4125?q=23.8103,90.4125(Dhaka)")
        assertEquals(QrContentType.GEO, geo.type)
        assertEquals("23.8103", geo.geo?.latitude)
        assertEquals("90.4125", geo.geo?.longitude)
        assertEquals("Dhaka", geo.geo?.label)

        val vcard = QrContentParser.parse(
            """
            BEGIN:VCARD
            FN:Karim Ahmed
            TEL:+8801700000000
            EMAIL:karim@example.com
            ORG:Dhaka Tech
            END:VCARD
            """.trimIndent()
        )
        assertEquals(QrContentType.CONTACT, vcard.type)
        assertEquals("Karim Ahmed", vcard.contact?.name)
        assertEquals("+8801700000000", vcard.contact?.phone)
        assertEquals("karim@example.com", vcard.contact?.email)
        assertEquals("Dhaka Tech", vcard.contact?.organization)
    }

    @Test
    fun buildsWhatsAppPayload() {
        val url = QrContentParser.buildWhatsAppPayload("+880 1711-000000", "Hi there")
        assertEquals("https://wa.me/8801711000000?text=Hi%20there", url)
    }

    @Test
    fun parsesPlainTextAndBangla() {
        val parsed = QrContentParser.parse("হ্যালো বাংলাদেশ", "QR Code")
        assertEquals(QrContentType.TEXT, parsed.type)
        assertEquals("হ্যালো বাংলাদেশ", parsed.displayTitle)
    }
}
