package com.garyflix.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

object C {
    val bg = Color(0xFF070707)
    val red = Color(0xFFE31B23)
    val card = Color(0xFF171717)
    val line = Color(0x1AFFFFFF)
    val dim = Color(0xA6FFFFFF)
    val mute = Color(0x66FFFFFF)
}

/** Elemento pulsable con borde rojo al enfocar (mando a distancia / teclado) y clic táctil. */
@Composable
fun Tv(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .then(if (focused) Modifier.border(3.dp, C.red, shape) else Modifier)
            .clip(shape)
            .clickable(onClick = onClick),
        content = content,
    )
}

@Composable
fun Btn(text: String, primary: Boolean = false, onClick: () -> Unit) {
    Tv(onClick, shape = RoundedCornerShape(10.dp)) {
        Box(
            Modifier.background(if (primary) C.red else Color(0x1AFFFFFF))
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White) }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = C.red,
    unfocusedBorderColor = Color(0x33FFFFFF),
    cursorColor = C.red,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = C.red,
    unfocusedLabelColor = C.dim,
)

@Composable
fun PosterCard(m: Media, modifier: Modifier = Modifier, progress: Float? = null, onClick: () -> Unit) {
    Tv(onClick, modifier) {
        Column(Modifier.background(Color(0x0AFFFFFF)).border(1.dp, C.line, RoundedCornerShape(12.dp))) {
            Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(Color(0x0DFFFFFF))) {
                if (m.poster != null) {
                    AsyncImage(m.poster, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(
                        m.name.take(1).uppercase(), fontSize = 44.sp, fontWeight = FontWeight.Black,
                        color = C.red, modifier = Modifier.align(Alignment.Center),
                    )
                }
                if (progress != null) {
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(Color(0x66000000))) {
                        Box(Modifier.fillMaxWidth(progress).height(4.dp).background(C.red))
                    }
                }
            }
            Text(
                m.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun MediaRow(title: String, items: List<Media>, progress: Map<String, Float> = emptyMap(), onOpen: (Media) -> Unit) {
    val list = remember(items) { items.distinctBy { it.id } }
    Column(Modifier.padding(bottom = 18.dp)) {
        Text(
            title, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            items(list) { m -> PosterCard(m, Modifier.width(132.dp), progress[m.id]) { onOpen(m) } }
        }
    }
}

/** Un item de LazyColumn con varios hijos apilados en vertical. */
fun LazyListScope.sec(content: @Composable ColumnScope.() -> Unit) {
    item { Column(content = content) }
}
