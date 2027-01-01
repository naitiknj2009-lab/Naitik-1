package com.nj.kingdomai

import org.json.JSONObject
import kotlin.math.tanh

/** Local inference for exported PPO actor weights. No screenshot parsing or touch control. */
class PpoPolicy private constructor(
    private val actions: List<String>,
    private val layers: List<Layer>,
    val observationSize: Int
) {
    private data class Layer(val weights: Array<FloatArray>, val bias: FloatArray)

    fun predict(observation: FloatArray, legalActions: BooleanArray): String {
        require(observation.size == observationSize) { "Observation size mismatch" }
        require(legalActions.size == actions.size) { "Action-mask size mismatch" }
        require(legalActions.any { it }) { "No legal action is available" }
        require(observation.all { it.isFinite() }) { "Observation contains non-finite values" }

        var values = observation.copyOf()
        layers.forEachIndexed { index, layer ->
            val output = FloatArray(layer.bias.size)
            for (row in layer.weights.indices) {
                var sum = layer.bias[row]
                for (column in values.indices) sum += layer.weights[row][column] * values[column]
                output[row] = if (index == layers.lastIndex) sum else tanh(sum)
            }
            values = output
        }

        var bestIndex = -1
        var bestValue = Float.NEGATIVE_INFINITY
        values.forEachIndexed { index, value ->
            if (legalActions[index] && value > bestValue) {
                bestValue = value
                bestIndex = index
            }
        }
        require(bestIndex >= 0) { "Policy did not produce a legal action" }
        return actions[bestIndex]
    }

    companion object {
        fun fromJson(json: JSONObject): PpoPolicy {
            require(json.optString("format") == "nj-kingdom-ppo-v1") { "Unsupported PPO policy format" }
            val observationSize = json.optInt("observation_size", 0)
            require(observationSize == 41) { "Expected a 41-value observation vector" }
            val actionArray = json.optJSONArray("actions")
                ?: throw IllegalArgumentException("Policy actions are missing")
            val actions = (0 until actionArray.length()).map { actionArray.getString(it) }
            require(actions.isNotEmpty()) { "Policy action list is empty" }

            val layerArray = json.optJSONArray("actor_layers")
                ?: throw IllegalArgumentException("Actor network weights are missing")
            require(layerArray.length() >= 1) { "Actor network has no layers" }
            var inputSize = observationSize
            val layers = (0 until layerArray.length()).map { layerIndex ->
                val item = layerArray.getJSONObject(layerIndex)
                val weightRows = item.getJSONArray("weights")
                val biasJson = item.getJSONArray("bias")
                require(weightRows.length() == biasJson.length()) { "Actor layer dimensions do not match" }
                val weights = Array(weightRows.length()) { row ->
                    val rowJson = weightRows.getJSONArray(row)
                    require(rowJson.length() == inputSize) { "Actor layer input dimension is invalid" }
                    FloatArray(rowJson.length()) { column ->
                        rowJson.getDouble(column).toFloat().also { require(it.isFinite()) }
                    }
                }
                val bias = FloatArray(biasJson.length()) { row ->
                    biasJson.getDouble(row).toFloat().also { require(it.isFinite()) }
                }
                inputSize = bias.size
                Layer(weights, bias)
            }
            require(inputSize == actions.size) { "Actor output count does not match the action list" }
            return PpoPolicy(actions, layers, observationSize)
        }
    }
}
