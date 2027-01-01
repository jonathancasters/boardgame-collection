package be.jonathancasters.boardgames.web

import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping

@Controller
class PrivacyController {
    /** Opens as a pop-up. Without JavaScript, the same text is a page. */
    @GetMapping("/privacy")
    fun privacy() = "privacy"
}
