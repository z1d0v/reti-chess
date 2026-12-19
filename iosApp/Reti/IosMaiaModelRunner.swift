import CoreML
import Foundation
import RetiShared

/// Apple CoreML bridge for Maia-3 (`5M` FP16).
///
/// Looks lazily for a compiled `maia3-5m.mlmodelc` resource inside the app bundle.
/// When not bundled yet, returns `nil` so `Maia3Engine` transparently falls back
/// to the built-in pure-Kotlin search engine with zero startup cost or external dependencies.
final class IosCoreMLMaiaBridge: NSObject, IosMaiaBridge {
    private let lock = NSLock()
    private var model: MLModel?
    private var loadAttempted = false

    private func loadModelIfNeeded() -> MLModel? {
        lock.lock()
        defer { lock.unlock() }
        if let existing = model { return existing }
        if loadAttempted { return nil }
        loadAttempted = true

        guard let url = Bundle.main.url(forResource: "maia3-5m", withExtension: "mlmodelc") else {
            #if DEBUG
            NSLog("Reti Maia-3 CoreML model not in the app bundle; falling back to the Kotlin engine")
            #endif
            return nil
        }
        let config = MLModelConfiguration()
        config.computeUnits = .all
        do {
            model = try MLModel(contentsOf: url, configuration: config)
            #if DEBUG
            NSLog("Reti Maia-3 CoreML loaded %@", url.lastPathComponent)
            #endif
        } catch {
            #if DEBUG
            NSLog("Reti Maia-3 CoreML failed to load: %@", String(describing: error))
            #endif
            model = nil
        }
        return model
    }

    func runPolicyInference(
        tokens: KotlinFloatArray,
        eloSelf: Float,
        eloOppo: Float
    ) -> KotlinFloatArray? {
        guard let mlModel = loadModelIfNeeded() else { return nil }
        do {
            let tokenArray = try MLMultiArray(shape: [1, 64, 12], dataType: .float32)
            let tokenPtr = tokenArray.dataPointer.bindMemory(to: Float32.self, capacity: Int(tokens.size))
            for i in 0..<Int(tokens.size) {
                tokenPtr[i] = tokens.get(index: Int32(i))
            }

            let eloSelfArray = try MLMultiArray(shape: [1], dataType: .float32)
            eloSelfArray[0] = NSNumber(value: eloSelf)

            let eloOppoArray = try MLMultiArray(shape: [1], dataType: .float32)
            eloOppoArray[0] = NSNumber(value: eloOppo)

            let provider = try MLDictionaryFeatureProvider(dictionary: [
                "tokens": MLFeatureValue(multiArray: tokenArray),
                "elo_self": MLFeatureValue(multiArray: eloSelfArray),
                "elo_oppo": MLFeatureValue(multiArray: eloOppoArray),
            ])

            let output = try mlModel.prediction(from: provider)
            guard let policyMultiArray = output.featureValue(for: "logits_move")?.multiArrayValue else {
                return nil
            }

            let count = policyMultiArray.count
            #if DEBUG
            NSLog("Reti Maia-3 CoreML inference logits=%d dtype=%@", count, String(describing: policyMultiArray.dataType.rawValue))
            #endif
            let result = KotlinFloatArray(size: Int32(count))
            switch policyMultiArray.dataType {
            case .float32:
                let ptr = policyMultiArray.dataPointer.bindMemory(to: Float32.self, capacity: count)
                for i in 0..<count {
                    result.set(index: Int32(i), value: ptr[i])
                }
            #if arch(arm64)
            case .float16:
                let ptr = policyMultiArray.dataPointer.bindMemory(to: Float16.self, capacity: count)
                for i in 0..<count {
                    result.set(index: Int32(i), value: Float(ptr[i]))
                }
            #endif
            default:
                for i in 0..<count {
                    result.set(index: Int32(i), value: policyMultiArray[i].floatValue)
                }
            }
            return result
        } catch {
            return nil
        }
    }

    func close() {
        lock.lock()
        model = nil
        lock.unlock()
    }
}
