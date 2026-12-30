package be.jonathancasters.boardgames.tour

import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.goTo
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Controller
import org.springframework.stereotype.Repository
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping

/** The shelf offers the tour to a friend until they finish or decline it. */
@Repository
class Tour(private val db: JdbcClient) {
    fun isOfferedTo(friend: Friend): Boolean =
        db.sql("select not tour_answered from people where id = :id").param("id", friend.id).query(Boolean::class.java).single()

    fun answered(person: Person) {
        db.sql("update people set tour_answered = true where id = :id").param("id", person.id).update()
    }
}

@Controller
class TourController(private val tour: Tour, private val people: People) {
    @GetMapping("/tour")
    fun show(model: Model): String {
        model.addAttribute("ownerName", people.owner().firstName)
        return "tour"
    }

    @PostMapping("/tour/done")
    fun done(@ModelAttribute("me") me: Person): Any {
        tour.answered(me)
        return goTo("/")
    }
}
