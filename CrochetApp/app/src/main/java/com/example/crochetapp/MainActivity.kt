package com.example.crochetapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import java.io.ByteArrayOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CrochetScannerScreen()
                }
            }
        }
    }
}

@Composable
fun CrochetScannerScreen() {
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Launcher que abre a câmera e devolve a foto capturada como Bitmap
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            isLoading = true
            errorMessage = null
            description = ""
            previewBitmap = null

            scope.launch {
                try {
                    // 1. Converte a foto da câmera para bytes JPEG
                    val stream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                    val byteArray = stream.toByteArray()

                    // 2. Empacota como Multipart com o nome "image" (igual ao @RequestParam("image") do Java)
                    val mediaType = okhttp3.MediaType.parse("image/jpeg")
                    val requestBody = okhttp3.RequestBody.create(mediaType, byteArray)
                    val part = MultipartBody.Part.createFormData("image", "receita.jpg", requestBody)
                    // 3. Chama o back-end Spring Boot
                    val response = RetrofitClient.api.analyzePattern(part)

                    // 4. Salva a descrição e converte o Base64 retornado em imagem
                    description = response.description
                    previewBitmap = base64ToBitmap(response.previewUrl)

                } catch (e: Exception) {
                    errorMessage = "Erro ao conectar: ${e.message}"
                } finally {
                    isLoading = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Leitor de Receita de Crochê",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { cameraLauncher.launch(null) },
            enabled = !isLoading
        ) {
            Text(text = if (isLoading) "Analisando..." else "Tirar Foto da Receita")
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(8.dp))
            Text("Interpretando pontos e gerando prévia...")
        }

        errorMessage?.let { error ->
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }

        previewBitmap?.let { bmp ->
            Text("Prévia da peça pronta:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Prévia da peça de crochê",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (description.isNotEmpty()) {
            Text("O que a IA entendeu da receita:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Remove o prefixo "data:image/png;base64," e converte o texto Base64 em um Bitmap do Android.
 */
fun base64ToBitmap(dataUrl: String): Bitmap? {
    return try {
        val pureBase64 = dataUrl.substringAfter("base64,", dataUrl)
        val decodedBytes = Base64.decode(pureBase64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    } catch (e: Exception) {
        null
    }
}