package be.jonathancasters.boardgames.notifications

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.security.KeyFactory
import java.security.KeyPair
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec

/** Made once. With other keys, every device would have to turn notifications on again. */
@Repository
class PushSender(private val db: JdbcClient) {
    val keys: KeyPair by lazy {
        val new = newKeys()
        db.sql("insert into push_sender (private_key, public_key) values (:private, :public) on conflict do nothing")
            .param("private", new.private.encoded).param("public", new.public.encoded).update()
        db.sql("select * from push_sender").query { row, _ ->
            KeyFactory.getInstance("EC").run { KeyPair(generatePublic(X509EncodedKeySpec(row.getBytes("public_key"))), generatePrivate(PKCS8EncodedKeySpec(row.getBytes("private_key")))) }
        }.single()
    }
}
