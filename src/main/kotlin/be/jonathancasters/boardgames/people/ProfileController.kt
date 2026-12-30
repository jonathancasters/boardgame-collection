package be.jonathancasters.boardgames.people

import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping

/** The page of whoever is signed in. */
@Controller
class ProfileController {
    @GetMapping("/me")
    fun show() = "me"
}
