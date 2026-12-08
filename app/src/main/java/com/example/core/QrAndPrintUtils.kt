package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.ServiceContract
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object QrAndPrintUtils {

    fun generateQrBitmap(payload: String, sizePx: Int = 512): Bitmap? {
        return try {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.parseColor("#0B2B26") else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun bitmapToBase64Png(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun formatFcfa(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(Locale.FRANCE)
        return "${nf.format(amount)} FCFA"
    }

    fun formatDateTime(millis: Long, lang: AppLanguage): String {
        val locale = if (lang == AppLanguage.FR) Locale.FRENCH else Locale.ENGLISH
        return SimpleDateFormat("dd MMM yyyy, HH:mm", locale).format(Date(millis))
    }

    fun buildLegalContractText(contract: ServiceContract, lang: AppLanguage): String {
        val legalizedDate = formatDateTime(contract.legalizedAtMillis ?: System.currentTimeMillis(), lang)
        val deadlineDate = formatDateTime(contract.auctionDeadlineMillis, lang)
        return if (lang == AppLanguage.FR) {
            """
            CONTRAT DE PRESTATION DE SERVICES LÉGALISÉ (RÉPUBLIQUE DU CAMEROUN / OHADA)
            Référence Contrat : ${contract.id}
            Empreinte de Légalisation : ${contract.legalizedHash ?: "EN_ATTENTE"}
            Date de Légalisation : $legalizedDate
            
            ENTRE LES SOUSSIGNÉS :
            1. LE CLIENT (MAÎTRE D'OUVRAGE) :
               Nom / Raison sociale : ${contract.clientName}
               Numéro CNI : ${contract.clientCni}
               Localisation : ${contract.clientLocation}
               Identifiant Plateforme : ${contract.clientUid}
               
            2. LE PRESTATAIRE ADJUDICATAIRE (ENTREPRISE) :
               Entreprise : ${contract.highestBidderName ?: "N/A"}
               Numéro RCCM : ${contract.highestBidderRccm ?: "N/A"}
               Numéro Contribuable (NIU) : ${contract.highestBidderNiu ?: "N/A"}
               Email Professionnel : ${contract.highestBidderEmail ?: "N/A"}
               Siège / Ville : ${contract.highestBidderLocation ?: "N/A"}
            
            OBJET DU CONTRAT :
            Titre : ${contract.title}
            Catégorie : ${contract.category}
            Description des travaux / services :
            ${contract.description}
            
            DURÉE & CONDITIONS FINANCIÈRES :
            Durée d'exécution : ${contract.durationText}
            Clôture des enchères : $deadlineDate
            Prix initial du marché : ${formatFcfa(contract.initialPriceFcfa)}
            Prix d'adjudication payé par l'entreprise : ${formatFcfa(contract.currentPriceFcfa)}
            Enveloppe de rémunération réservée par le client : ${formatFcfa(contract.clientPayPackageFcfa)}
            
            CLAUSES LÉGALES :
            Le présent contrat a été attribué au plus offrant dans le cadre du marché aux enchères AuctionMarket, signé numériquement, tamponné et légalisé par la plateforme.
            Code QR Vérifiable : ${contract.qrPayload ?: contract.id}
            
            [SIGNÉ NUMÉRIQUEMENT PAR LE CLIENT]    [SIGNÉ NUMÉRIQUEMENT PAR L'ENTREPRISE]    [CACHET & LÉGALISATION AUCTIONMARKET]
            """.trimIndent()
        } else {
            """
            LEGALIZED SERVICE CONTRACT AGREEMENT (REPUBLIC OF CAMEROON / OHADA)
            Contract Reference: ${contract.id}
            Legalization Seal Hash: ${contract.legalizedHash ?: "PENDING"}
            Date Legalized: $legalizedDate
            
            BETWEEN THE UNDERSIGNED PARTIES:
            1. THE CLIENT (CONTRACTING PARTY):
               Full Name: ${contract.clientName}
               CNI Number: ${contract.clientCni}
               Location: ${contract.clientLocation}
               Platform UID: ${contract.clientUid}
               
            2. THE WINNING SERVICE PROVIDER (COMPANY):
               Company Name: ${contract.highestBidderName ?: "N/A"}
               RCCM Number: ${contract.highestBidderRccm ?: "N/A"}
               Taxpayer Number (NIU): ${contract.highestBidderNiu ?: "N/A"}
               Corporate Email: ${contract.highestBidderEmail ?: "N/A"}
               Location: ${contract.highestBidderLocation ?: "N/A"}
            
            SCOPE OF WORK & SERVICES:
            Title: ${contract.title}
            Service Category: ${contract.category}
            Detailed Scope:
            ${contract.description}
            
            DURATION & FINANCIAL TERMS:
            Contract Duration: ${contract.durationText}
            Auction Closing Timestamp: $deadlineDate
            Initial Market Price: ${formatFcfa(contract.initialPriceFcfa)}
            Winning Auction Purchase Price Paid: ${formatFcfa(contract.currentPriceFcfa)}
            Client Reserved Compensation Package: ${formatFcfa(contract.clientPayPackageFcfa)}
            
            LEGALIZATION & ATTESTATION:
            Awarded to the highest bidder on AuctionMarket, digitally signed, officially stamped, and legalized.
            Scannable QR Verification Payload: ${contract.qrPayload ?: contract.id}
            
            [DIGITALLY SIGNED BY CLIENT]    [DIGITALLY SIGNED BY COMPANY]    [OFFICIAL AUCTIONMARKET STAMP & SEAL]
            """.trimIndent()
        }
    }

    fun printLegalContract(context: Context, contract: ServiceContract, lang: AppLanguage) {
        val qrPayload = contract.qrPayload ?: "AUCTIONMARKET|${contract.id}|${contract.legalizedHash.orEmpty()}"
        val qrBitmap = generateQrBitmap(qrPayload, 260)
        val qrImgTag = if (qrBitmap != null) {
            "<img src=\"data:image/png;base64,${bitmapToBase64Png(qrBitmap)}\" width=\"130\" height=\"130\" />"
        } else {
            ""
        }
        val bodyHtml = escapeHtml(buildLegalContractText(contract, lang)).replace("\n", "<br/>")
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <style>
                body { font-family: Georgia, serif; color: #10201D; padding: 28px; line-height: 1.5; }
                .header { border-bottom: 3px solid #0B2B26; padding-bottom: 12px; margin-bottom: 18px; display: flex; justify-content: space-between; align-items: center; }
                .brand { color: #0B2B26; font-size: 22px; font-weight: bold; }
                .stamp { border: 2px solid #C59B27; color: #0B2B26; padding: 8px 14px; font-weight: bold; display: inline-block; margin-top: 16px; border-radius: 6px; }
                .qr-box { margin-top: 18px; padding: 12px; border: 1px solid #C4CEC9; display: inline-block; text-align: center; }
                .footer { margin-top: 24px; font-size: 11px; color: #4B615C; border-top: 1px solid #C4CEC9; padding-top: 10px; }
              </style>
            </head>
            <body>
              <div class="header">
                <div>
                  <div class="brand">AUCTIONMARKET CAMEROON</div>
                  <div>Official Legalized Service Contract</div>
                </div>
                <div>$qrImgTag</div>
              </div>
              <div>$bodyHtml</div>
              <div class="stamp">SIGNED • STAMPED • LEGALIZED • VERIFIED</div>
              <div class="footer">
                Platform Creator: Atsama Owona Jules Deric • atsamaderic2@gmail.com • +237 6 78 07 05 24 • https://atsama-dr.vercel.app
              </div>
            </body>
            </html>
        """.trimIndent()

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val jobName = "AuctionMarket_Contract_${contract.id}"
                val printAdapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
