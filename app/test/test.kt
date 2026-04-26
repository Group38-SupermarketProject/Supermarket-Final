package testutils

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ExampleTest : StringSpec({
    "math still works" {
        (2 + 2) shouldBe 4
    }
}) 