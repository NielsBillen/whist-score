package be.niels.billen.whistscore.feature.game

import be.niels.billen.whistscore.feature.core.PlayerId
import be.niels.billen.whistscore.feature.core.Round
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe

// Regression for the AbandonceInTrump round being collapsed into Round.Abandonce
// on serialization (both RoundType entries used to save to the same DTO).
class RoundDtoTest : FreeSpec() {
    private val abandonceInTrump =
        Round.AbandonceInTrump(PlayerId.Player1, playerWon = true)

    init {
        "an abandonce in trump round survives the dto round-trip" - {
            val round =
                (Game.DEFAULT + abandonceInTrump)
                    .toDto()
                    .value
                    .rounds
                    .first()

            round is Round.AbandonceInTrump
            round shouldBe abandonceInTrump
        }

        "the existing abandonce label still decodes to the abandonce subtype" - {
            val value =
                RoundDto.Abandonce(PlayerId.Player1, playerWon = false).value

            value shouldBe Round.Abandonce(PlayerId.Player1, playerWon = false)
        }
    }
}
