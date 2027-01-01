package com.ff.easydrag

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp

/**
 * Deteksi target dari frame screen capture.
 * Model: model.tflite di assets — harus ada.
 * Output: list DetectedTarget (kepala/badan) dengan koordinat layar.
 *
 * RUNTIME: drop model.tflite di app/src/main/assets/
 * Model harus output bounding box + class (head/body) atau person.
 * Kalau model COCO person: heuristik kepala = top 25% bounding box.
 */
class Detector(context: Context) {

    data class DetectedTarget(
        val x: Int, val y: Int,
        val w: Int, val h: Int,
        val isHead: Boolean,
        val confidence: Float
    )

    private val interpreter: Interpreter
    private val inputSize: Int

    init {
        val model = FileUtil.loadMappedFile(context, "model.tflite")
        interpreter = Interpreter(model)
        inputSize = interpreter.getInputTensor(0).shape()[1]
    }

    /**
     * Deteksi dari bitmap full screen.
     * Return list target relatif terhadap bitmap (koordinat piksel layar).
     */
    fun detect(bitmap: Bitmap): List<DetectedTarget> {
        val imgProcessor = ImageProcessor.Builder()
            .add(ResizeOp(inputSize, inputSize, ResizeOp.ResizeMethod.BILINEAR))
            .build()
        val tensorImage = TensorImage.fromBitmap(bitmap)
        val processed = imgProcessor.process(tensorImage)

        val output = Array(1) { Array(10) { FloatArray(4) } }
        // RUNTIME: sesuaikan output shape dengan model yang dipakai
        // Contoh ini asumsi output [1][10][4]: [ymin, xmin, ymax, xmax] person
        try {
            interpreter.run(processed.buffer, output)
        } catch (_: Throwable) {
            return emptyList()
        }

        val scaleX = bitmap.width.toFloat() / inputSize
        val scaleY = bitmap.height.toFloat() / inputSize
        val targets = mutableListOf<DetectedTarget>()

        for (i in 0 until 10) {
            val box = output[0][i]
            val ymin = box[0]; val xmin = box[1]; val ymax = box[2]; val xmax = box[3]
            if (ymax <= ymin || xmax <= xmin) continue
            val x = (xmin * scaleX).toInt()
            val y = (ymin * scaleY).toInt()
            val w = ((xmax - xmin) * scaleX).toInt()
            val h = ((ymax - ymin) * scaleY).toInt()
            if (w < 20 || h < 40) continue

            // Heuristik: kepala = 25% atas bounding box, badan = sisanya
            val headY = y
            val headH = (h * 0.25f).toInt()
            targets.add(DetectedTarget(
                x + w / 2, headY + headH / 2, w, headH, true, 0.8f))
            targets.add(DetectedTarget(
                x + w / 2, y + h * 0.6f.toInt(), w, (h * 0.4f).toInt(), false, 0.8f))
        }
        return targets
    }

    fun close() { interpreter.close() }
}