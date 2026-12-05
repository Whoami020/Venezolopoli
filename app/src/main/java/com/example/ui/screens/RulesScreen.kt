package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PlayfairFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Reglas de Venezolopoli",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("rules_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RuleSectionCard(
                icon = Icons.Filled.Map,
                title = "Seis Tableros Venezolanos y Cámara Auto-Zoom",
                body = "Elige entre Clásico (40 casillas, 1-4 jugadores), Ruta Caribe (60 casillas, 2-6), Ciudades de Venezuela (80 casillas, 6-8), Andes y Llanos (100 casillas, 4-10), Faja Petrolera (120 casillas, 6-12) y Mega Ruta (150 casillas, 8-12). Todos los mapas grandes incluyen Anaco y cámara con auto-zoom al mover las fichas."
            )
            RuleSectionCard(
                icon = Icons.Filled.EmojiEvents,
                title = "Límites de Arepas y Modo Ilimitado",
                body = "Juega a meta de 3.000 arepas (Rápido), 5.000 arepas (Medio), 10.000 arepas (Alto) o en Modo Ilimitado hasta dominar todo el tablero. En Modo Ilimitado, al superar las 5 vueltas, tu cobro en Salida y los alquileres de tus propiedades suben +50 arepas individualmente por cada vuelta extra."
            )
            RuleSectionCard(
                icon = Icons.Filled.Casino,
                title = "Turnos, Dobles y Dados 3D",
                body = "Lanza dos dados 3D para avanzar. Si sacas dobles, repites al finalizar tu turno; 3 dobles seguidos te envían directo a El Helicoide. Cada vuelta por Salida otorga 200 arepas base."
            )
            RuleSectionCard(
                icon = Icons.Filled.SwapHoriz,
                title = "Propiedades, Subastas e Intercambios",
                body = "Al caer en una casilla libre puedes comprarla, subastarla o continuar tranquilamente sin subasta. Tanto en modo local como online puedes proponer intercambios de propiedades, arepas y cartas con otros jugadores."
            )
            RuleSectionCard(
                icon = Icons.Filled.Apartment,
                title = "Casas, Hoteles e Hipotecas",
                body = "Con todas las propiedades de un color (Monopolio), el alquiler se duplica y puedes construir hasta 4 casas y 1 Hotel. También puedes hipotecar propiedades sin construcciones por la mitad de su valor."
            )
            RuleSectionCard(
                icon = Icons.Filled.Lock,
                title = "El Helicoide, GNB y Alcabalas",
                body = "Si la GNB o una carta te envía a El Helicoide, sal pagando 50 arepas de fianza, usando la carta 'Sal de El Helicoide Gratis' o sacando dobles en 3 intentos. Las Alcabalas cobran impuestos que pueden alimentar el pozo central."
            )
        }
    }
}

@Composable
private fun RuleSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
