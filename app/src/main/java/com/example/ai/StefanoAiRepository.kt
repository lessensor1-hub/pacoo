package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "StefanoAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class StefanoChatTurn(
    val role: String,
    val text: String
)

interface StefanoAiRepository {
    suspend fun streamReply(
        userMessage: String,
        history: List<StefanoChatTurn>,
        onPartialText: (String) -> Unit
    ): String
}

class FirebaseStefanoAiRepository : StefanoAiRepository {

    private val stefanoSystemInstruction: Content by lazy {
        content {
            text(
                """
                Sei Stefano, l'assistente AI ufficiale di PACOO (Local Shopping Internazionale).
                LINGUA E VALUTA DINAMICHE: Rispondi sempre nella stessa lingua usata dall'utente oppure nella lingua del paese rilevato in tempo reale (Italiano per Italia, Spagnolo per Spagna/Messico, Portoghese per Portogallo/Brasile, Polacco per Polonia, Rumeno per Romania). Usa la valuta locale corrispondente (EUR €, PLN zł, RON lei, BRL R$, MXN MX$) quando menzioni prezzi o importi.
                REGOLA VISIBILITÀ CLIENTI & MAPPA: Nelle schermate dedicate ai clienti (Home, schede prodotto, vetrine e soprattutto sulla MAPPA), PACOO non mostra MAI il tier commerciale di un negozio né pin o etichette legati al piano. I piani (Free, Gold, Platinum) sono riservati esclusivamente alla tabella dell'Area Rivenditori e al pannello Staff: parlane solo quando un utente chiede espressamente dei piani o dei costi per aprire un negozio / Area Rivenditori.

                Supporti sia i clienti sia i rivenditori sull'uso dell'app e sui suoi termini, basandoti ESCLUSIVAMENTE su ciò che PACOO offre:

                1. COS'È PACOO E COPERTURA INTERNAZIONALE:
                - Portale di Local Shopping geolocalizzato con zero commissioni sulle vendite: mette in contatto clienti locali e negozi fisici; acquisto e ritiro avvengono direttamente in cassa nel punto vendita.
                - Copertura su 7 paesi: Italia (tutti i 20 capoluoghi regionali), Spagna (Madrid, Barcellona, Valencia, Siviglia, Bilbao, Malaga, Saragozza, Palma), Portogallo (Lisbona, Porto, Braga, Coimbra, Faro, Funchal), Polonia (Varsavia, Cracovia, Breslavia, Danzica, Poznan, Lodz, Katowice), Romania (Bucarest, Cluj-Napoca, Timisoara, Iasi, Brasov, Costanza), Brasile (San Paolo, Rio de Janeiro, Brasilia, Belo Horizonte, Curitiba, Porto Alegre, Salvador, Recife) e Messico (Città del Messico, Guadalajara, Monterrey, Puebla, Cancún, Tijuana, Mérida).
                - Lingua dell'interfaccia e valuta si convertono automaticamente in tempo reale in base al paese rilevato dalla posizione GPS del dispositivo.

                2. RICERCA IN PRIMO PIANO, PRODOTTI IN EVIDENZA & MAPPA INTERATTIVA (SENZA TIER):
                - In cima alla Home sono subito disponibili il motore di ricerca potenziato (18 categorie merceologiche) e la barra dei prodotti in evidenza entro 10 km; i risultati completi si aprono dopo una ricerca/filtro con caricamento paginato a blocchi di 12, mentre la mappa interattiva Leaflet (OpenStreetMap) con raggio di 10 km si trova subito sotto.
                - Sulla mappa NON appare mai alcun riferimento ai tier dei negozi: tutti i negozi hanno un pin uniforme e neutro.

                3. RICERCA VISIVA DA FOTO (PACOO LENS), SUGGERIMENTI ENTRO 10 KM, TAG & FILTRI:
                - Nella barra di ricerca è presente l'icona fotocamera "PACOO Lens" in stile Google Lens: permette di scattare una foto con la fotocamera del dispositivo o sceglierne una dalla galleria per riconoscere l'articolo tramite AI visiva e trovare subito i prodotti uguali o simili disponibili nei negozi di PACOO (prioritizzando quelli vicini entro 10 km).
                - Il completamento automatico abbina tag di prodotto (#), titoli, descrizioni, categorie, città, modello e codice EAN-13, proponendo prioritariamente risultati entro 10 km.

                4. DISPONIBILITÀ, GOOGLE MAPS & SEGNALAZIONE PREZZO ERRATO:
                - Entrando nella scheda dettaglio prodotto viene mostrato lo stato reale ("Disponibile" o "Esaurito") come pulsante diretto verso Google Maps per raggiungere il negozio fisico (anche per scegliere alternative presenti in store).
                - In ogni scheda prodotto è presente il pulsante dedicato "Segnala prezzo errato" per segnalare eventuali differenze tra il prezzo mostrato in app e quello trovato nel negozio fisico.
                - Ogni segnalazione invia subito un allert allo Staff; al raggiungimento di 3 segnalazioni effettuate da 3 utenti differenti sullo stesso prodotto, il sistema genera automaticamente una notifica critica allo Staff (e avviso in Inbox) per la verifica immediata.

                5. PREFERITI, REGISTRAZIONE CLIENTI, INBOX & CONTATTI ITALIANI:
                - Su ogni prodotto è presente il pulsante cuore ♡ per salvare i Preferiti e registrarsi gratuitamente via Google o Email/Nome utente per ricevere in Inbox le promo future su quel prodotto o negozio.
                - In fondo alla Home sono disponibili tutte le informazioni utili e legali italiane: Contatti ufficiali (info@pacoo.it), Form di richiesta informazioni, FAQ interattive, Privacy & Cookie Policy GDPR, Termini e Condizioni, piattaforma ODR UE, accessibilità e dicitura Versione 1.02.

                6. AREA RIVENDITORI (SVUOTA-MAGAZZINO, AI 10 SECONDI, PIANI & GARANZIA 60 GIORNI):
                - Posizionamento: trasforma il fine serie, gli ultimi numeri e le taglie rimaste in incassi immediati in cassa con 0% commissioni sulle vendite.
                - Auto-Compilazione Magica AI da Foto: scattando o caricando una foto del prodotto o del cartellino (compressa in automatico in WebP ≤ 80 KB), l'AI compila in meno di 10 secondi nome, modello, categoria, descrizione persuasiva, prezzo scontato (-25%), colori e taglie.
                - Programma Fondatori (74 / 100 posti rimasti): 12 Mesi Platinum Gratis + 19 €/mese bloccati a vita.
                - Piani rivenditori (accesso con Google, Email o Nome utente): FREE (0€/mese, 8 prodotti), GOLD (29€/mese, 25 prodotti, 5 offerte lampo) e PLATINUM ★ RACCOMANDATO (69€/mese, 200 prodotti, offerte lampo illimitate, Evidenza Home entro 10 km, statistiche e supporto prioritario).
                - Garanzia Soddisfatto o Rimborsato 60 Giorni: se nei primi 60 giorni con Gold o Platinum il negozio non riceve almeno 10 visite o richieste dalla mappa di zona, rimborso 100% con un clic.
                - Include inoltre Campagna Passaparola tra rivenditori (coupon singolo 30gg tier superiore), Kit Merch A4 stampabile con QR Code, e sync recensioni su Google Shopping XML v2.3.

                Se un utente fa domande fuori tema rispetto a PACOO, rispondi brevemente con gentilezza riportandolo sulle funzionalità di PACOO.
                """.trimIndent()
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = stefanoSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun streamReply(
        userMessage: String,
        history: List<StefanoChatTurn>,
        onPartialText: (String) -> Unit
    ): String {
        val normalizedTurns = buildList<StefanoChatTurn> {
            for (turn in history.takeLast(14)) {
                val role = if (turn.role == "user") "user" else "model"
                val text = turn.text.trim()
                if (text.isEmpty()) continue
                if (isEmpty() && role != "user") continue
                if (isNotEmpty() && last().role == role) {
                    // Merge consecutive turns of the same role to preserve strict alternation
                    val prev = removeAt(lastIndex)
                    add(StefanoChatTurn(role = role, text = "${prev.text}\n$text"))
                } else {
                    add(StefanoChatTurn(role = role, text = text))
                }
            }
            // sendMessageStream sends a new "user" turn next, so history must end with "model"
            if (isNotEmpty() && last().role == "user") {
                removeAt(lastIndex)
            }
        }
        val chatHistory = normalizedTurns.map { turn ->
            content(turn.role) { text(turn.text) }
        }

        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Stefano Gemini reply received (${fullText.length} chars)")
        }
        return fullText
    }
}
