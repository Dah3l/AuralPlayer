// Generador QR mínimo propio (modo byte, corrección M,
// versiones 1-6: hasta 106 bytes, de sobra para la invitación
// Jam local de ~45 caracteres).
//
// Decisión: NO se añade ZXing. Su core son ~590 KB de jar y,
// con la minificación apagada en release, entraría entero en
// el APK por pintar un solo QR de texto corto y fijo. Este
// codificador es código propio (~250 líneas), sin dependencias,
// y el escaneo no lo necesita: la cámara del sistema lee el QR
// y abre el enlace aural://jamlocal (ver LocalJamInvite).
// Si algún día hace falta escanear dentro de la app o QR más
// grandes que la versión 6, esto se sustituye entonces.
package com.aural.player.shared

/** Matriz QR lista para pintar: true = módulo oscuro. */
class QrMatrix(val size: Int, private val modules: BooleanArray) {
    fun isDark(x: Int, y: Int): Boolean = modules[y * size + x]
}

// Tablas nivel M, versiones 1..6 (índice 0 sin uso):
// codewords totales, EC por bloque, bloques, datos por bloque.
private val QR_TOTAL_CW = intArrayOf(0, 26, 44, 70, 100, 134, 172)
private val QR_EC_PER_BLOCK = intArrayOf(0, 10, 16, 26, 18, 24, 16)
private val QR_BLOCKS = intArrayOf(0, 1, 1, 1, 2, 2, 4)
private val QR_DATA_PER_BLOCK = intArrayOf(0, 16, 28, 44, 32, 43, 27)
private val QR_REMAINDER_BITS = intArrayOf(0, 0, 7, 7, 7, 7, 7)
private val QR_ALIGNMENT: Array<IntArray> = arrayOf(
    intArrayOf(),
    intArrayOf(),
    intArrayOf(6, 18),
    intArrayOf(6, 22),
    intArrayOf(6, 26),
    intArrayOf(6, 30),
    intArrayOf(6, 34)
)

/**
 * Codifica [text] como QR byte/M en la versión más pequeña que
 * quepa (1-6). Null si pasa de 106 bytes UTF-8.
 */
fun qrCodeMatrix(text: String): QrMatrix? {
    val data = text.encodeToByteArray()
    var version = 0
    for (v in 1..6) {
        val capacityBits = QR_DATA_PER_BLOCK[v] * QR_BLOCKS[v] * 8
        // Indicador de modo (4) + longitud (8) + datos.
        if (12 + data.size * 8 <= capacityBits) {
            version = v
            break
        }
    }
    if (version == 0) return null

    val codewords = buildCodewords(data, version)
    // Se prueba cada máscara y gana la de menor penalización;
    // cualquier máscara es válida si su formato lo anuncia.
    var best: QrMatrix? = null
    var bestPenalty = Int.MAX_VALUE
    for (mask in 0..7) {
        val matrix = drawMatrix(codewords, version, mask)
        val penalty = penaltyScore(matrix)
        if (penalty < bestPenalty) {
            bestPenalty = penalty
            best = matrix
        }
    }
    return best
}

/** Bits de datos + relleno, bloques, EC e intercalado. */
private fun buildCodewords(data: ByteArray, version: Int): IntArray {
    val dataCapacity = QR_DATA_PER_BLOCK[version] * QR_BLOCKS[version]
    val bits = ArrayList<Boolean>(dataCapacity * 8)
    fun appendBits(value: Int, length: Int) {
        for (i in length - 1 downTo 0) {
            bits.add((value ushr i) and 1 != 0)
        }
    }
    appendBits(0b0100, 4) // modo byte
    appendBits(data.size, 8) // longitud (versiones 1-9)
    for (byte in data) appendBits(byte.toInt() and 0xFF, 8)
    // Terminador y alineación a byte.
    val terminator = minOf(4, dataCapacity * 8 - bits.size)
    repeat(terminator) { bits.add(false) }
    while (bits.size % 8 != 0) bits.add(false)
    // Bytes de relleno alternos 0xEC, 0x11.
    var pad = 0xEC
    while (bits.size < dataCapacity * 8) {
        appendBits(pad, 8)
        pad = pad xor 0xEC xor 0x11
    }
    val dataCw = IntArray(dataCapacity)
    for (i in dataCw.indices) {
        var value = 0
        for (j in 0..7) {
            value = (value shl 1) or if (bits[i * 8 + j]) 1 else 0
        }
        dataCw[i] = value
    }

    // Bloques secuenciales (en M 1-6 todos del mismo tamaño),
    // EC Reed-Solomon por bloque e intercalado datos y EC.
    val blocks = QR_BLOCKS[version]
    val perBlock = QR_DATA_PER_BLOCK[version]
    val ecLength = QR_EC_PER_BLOCK[version]
    val divisor = reedSolomonDivisor(ecLength)
    val blockData = Array(blocks) { b ->
        dataCw.copyOfRange(b * perBlock, (b + 1) * perBlock)
    }
    val blockEc = Array(blocks) { b ->
        reedSolomonRemainder(blockData[b], divisor)
    }
    val result = IntArray(QR_TOTAL_CW[version])
    var index = 0
    for (i in 0 until perBlock) {
        for (b in 0 until blocks) result[index++] = blockData[b][i]
    }
    for (i in 0 until ecLength) {
        for (b in 0 until blocks) result[index++] = blockEc[b][i]
    }
    return result
}

// --- Reed-Solomon sobre GF(256), polinomio primitivo 0x11D ---

private fun gfMultiply(x: Int, y: Int): Int {
    var z = 0
    for (i in 7 downTo 0) {
        z = (z shl 1) xor if (z ushr 7 != 0) 0x11D else 0
        if ((y ushr i) and 1 != 0) z = z xor x
    }
    return z
}

private fun reedSolomonDivisor(degree: Int): IntArray {
    val result = IntArray(degree)
    result[degree - 1] = 1
    var root = 1
    for (i in 0 until degree) {
        for (j in result.indices) {
            result[j] = gfMultiply(result[j], root)
            if (j + 1 < result.size) {
                result[j] = result[j] xor result[j + 1]
            }
        }
        root = gfMultiply(root, 0x02)
    }
    return result
}

private fun reedSolomonRemainder(
    data: IntArray,
    divisor: IntArray
): IntArray {
    val result = IntArray(divisor.size)
    for (byte in data) {
        val factor = byte xor result[0]
        result.copyInto(result, 0, 1)
        result[result.size - 1] = 0
        for (i in result.indices) {
            result[i] = result[i] xor
                gfMultiply(divisor[i], factor)
        }
    }
    return result
}

// --- Dibujo de la matriz ---

private fun drawMatrix(
    codewords: IntArray,
    version: Int,
    mask: Int
): QrMatrix {
    val size = version * 4 + 17
    val modules = BooleanArray(size * size)
    val function = BooleanArray(size * size)
    fun setFunction(x: Int, y: Int, dark: Boolean) {
        if (x in 0 until size && y in 0 until size) {
            modules[y * size + x] = dark
            function[y * size + x] = true
        }
    }

    // Patrones de temporización.
    for (i in 0 until size) {
        setFunction(6, i, i % 2 == 0)
        setFunction(i, 6, i % 2 == 0)
    }
    // Buscadores con separador en tres esquinas.
    fun finder(cx: Int, cy: Int) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val dist = maxOf(
                    kotlin.math.abs(dx), kotlin.math.abs(dy)
                )
                setFunction(
                    cx + dx, cy + dy, dist != 2 && dist != 4
                )
            }
        }
    }
    finder(3, 3)
    finder(size - 4, 3)
    finder(3, size - 4)
    // Alineación (sin pisar los buscadores).
    val centers = QR_ALIGNMENT[version]
    for (cy in centers) {
        for (cx in centers) {
            val nearFinder =
                (cx == centers.first() && cy == centers.first()) ||
                    (cx == centers.first() &&
                        cy == centers.last()) ||
                    (cx == centers.last() &&
                        cy == centers.first())
            if (nearFinder) continue
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val dist = maxOf(
                        kotlin.math.abs(dx),
                        kotlin.math.abs(dy)
                    )
                    setFunction(cx + dx, cy + dy, dist != 1)
                }
            }
        }
    }
    // Reserva del formato (se rellena al final) y módulo oscuro.
    for (i in 0..8) {
        if (i != 6) {
            setFunction(8, i, false)
            setFunction(i, 8, false)
        }
    }
    for (i in 0..7) setFunction(size - 1 - i, 8, false)
    for (i in 0..6) setFunction(8, size - 7 + i, false)
    setFunction(8, size - 8, true)

    // Datos en zigzag desde abajo a la derecha, saltando la
    // columna de temporización; máscara sobre módulos de datos.
    val totalBits = codewords.size * 8 + QR_REMAINDER_BITS[version]
    var bitIndex = 0
    var upward = true
    var right = size - 1
    while (right >= 1) {
        if (right == 6) right = 5
        for (vertical in 0 until size) {
            val y = if (upward) size - 1 - vertical else vertical
            for (dx in 0..1) {
                val x = right - dx
                if (function[y * size + x]) continue
                var dark = false
                if (bitIndex < codewords.size * 8) {
                    val byte = codewords[bitIndex / 8]
                    dark = (byte ushr (7 - bitIndex % 8)) and 1 != 0
                }
                if (bitIndex < totalBits) bitIndex++
                if (maskApplies(mask, x, y)) dark = !dark
                modules[y * size + x] = dark
            }
        }
        upward = !upward
        right -= 2
    }

    // Información de formato: nivel M (00) + máscara, BCH.
    val formatData = mask // (indicador M = 0) shl 3 or mask
    var remainder = formatData
    repeat(10) {
        remainder = (remainder shl 1) xor
            if (remainder ushr 9 != 0) 0x537 else 0
    }
    val formatBits = ((formatData shl 10) or remainder) xor 0x5412
    fun formatBit(i: Int): Boolean =
        (formatBits ushr i) and 1 != 0
    for (i in 0..5) setFunction(8, i, formatBit(i))
    setFunction(8, 7, formatBit(6))
    setFunction(8, 8, formatBit(7))
    setFunction(7, 8, formatBit(8))
    for (i in 9..14) setFunction(14 - i, 8, formatBit(i))
    for (i in 0..7) setFunction(size - 1 - i, 8, formatBit(i))
    for (i in 8..14) {
        setFunction(8, size - 15 + i, formatBit(i))
    }
    setFunction(8, size - 8, true)

    return QrMatrix(size, modules)
}

private fun maskApplies(mask: Int, x: Int, y: Int): Boolean =
    when (mask) {
        0 -> (x + y) % 2 == 0
        1 -> y % 2 == 0
        2 -> x % 3 == 0
        3 -> (x + y) % 3 == 0
        4 -> (x / 3 + y / 2) % 2 == 0
        5 -> (x * y) % 2 + (x * y) % 3 == 0
        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
        else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
    }

// --- Penalización de máscara (reglas estándar del QR) ---

private fun penaltyScore(matrix: QrMatrix): Int {
    val size = matrix.size
    var score = 0
    // Regla 1: rachas de 5+ iguales en filas y columnas.
    for (y in 0 until size) {
        score += runPenalty(size) { x -> matrix.isDark(x, y) }
        score += runPenalty(size) { x -> matrix.isDark(y, x) }
    }
    // Regla 2: bloques 2x2 del mismo color.
    for (y in 0 until size - 1) {
        for (x in 0 until size - 1) {
            val color = matrix.isDark(x, y)
            if (color == matrix.isDark(x + 1, y) &&
                color == matrix.isDark(x, y + 1) &&
                color == matrix.isDark(x + 1, y + 1)
            ) {
                score += 3
            }
        }
    }
    // Regla 3: patrón tipo buscador con 4 claros a un lado.
    for (y in 0 until size) {
        for (x in 0 until size) {
            if (x + 11 <= size && finderLike(matrix, x, y, true)) {
                score += 40
            }
            if (y + 11 <= size && finderLike(matrix, x, y, false)) {
                score += 40
            }
        }
    }
    // Regla 4: proporción de oscuros lejos del 50%.
    var dark = 0
    for (y in 0 until size) {
        for (x in 0 until size) {
            if (matrix.isDark(x, y)) dark++
        }
    }
    val total = size * size
    val deviation = kotlin.math.abs(dark * 20 - total * 10)
    score += (deviation + total - 1) / total * 10
    return score
}

private fun runPenalty(
    size: Int,
    isDark: (Int) -> Boolean
): Int {
    var score = 0
    var runColor = isDark(0)
    var runLength = 1
    for (i in 1 until size) {
        if (isDark(i) == runColor) {
            runLength++
        } else {
            if (runLength >= 5) score += 3 + (runLength - 5)
            runColor = isDark(i)
            runLength = 1
        }
    }
    if (runLength >= 5) score += 3 + (runLength - 5)
    return score
}

private fun finderLike(
    matrix: QrMatrix,
    x: Int,
    y: Int,
    horizontal: Boolean
): Boolean {
    // 10111010000 o 00001011101 en la dirección pedida.
    fun cell(i: Int): Boolean = if (horizontal) {
        matrix.isDark(x + i, y)
    } else {
        matrix.isDark(x, y + i)
    }
    val patternA = booleanArrayOf(
        true, false, true, true, true, false, true,
        false, false, false, false
    )
    val patternB = booleanArrayOf(
        false, false, false, false, true, false, true,
        true, true, false, true
    )
    var matchA = true
    var matchB = true
    for (i in 0..10) {
        if (cell(i) != patternA[i]) matchA = false
        if (cell(i) != patternB[i]) matchB = false
    }
    return matchA || matchB
}
