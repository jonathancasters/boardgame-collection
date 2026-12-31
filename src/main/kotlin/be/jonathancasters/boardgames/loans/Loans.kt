package be.jonathancasters.boardgames.loans

import arrow.core.getOrElse
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.PersonName
import be.jonathancasters.boardgames.people.personMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
class Loans(private val db: JdbcClient) {

    /** The longest away first. */
    fun all(): List<Loan> =
        db.sql(
            """
            select l.game_id, l.since, l.name as typed_name, p.* from loans l left join people p on p.id = l.person_id
            order by l.since, l.game_id
            """,
        ).query { row, number ->
            val typed = row.getString("typed_name")
            val borrower = if (typed == null) KnownBorrower(personMapper.mapRow(row, number) as Friend)
            else OtherBorrower(PersonName.of(typed).getOrElse { error("Stored name is not valid: $it") })
            Loan(row.getLong("game_id"), borrower, row.getObject("since", LocalDate::class.java))
        }.list()

    /** When it was lent already, it went on to someone else. */
    fun start(loan: Loan) {
        db.sql(
            """
            insert into loans (game_id, person_id, name, since) values (:game, :person, :name, :since)
            on conflict (game_id) do update set person_id = excluded.person_id, name = excluded.name, since = excluded.since
            """,
        ).param("game", loan.gameId)
            .param("person", (loan.borrower as? KnownBorrower)?.friend?.id)
            .param("name", (loan.borrower as? OtherBorrower)?.name)
            .param("since", loan.since).update()
    }

    fun end(gameId: Long) {
        db.sql("delete from loans where game_id = :game").param("game", gameId).update()
    }
}
