package tn.iit.gestionstages.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RevocationsCsr {
    private final JdbcTemplate jdbc;

    public RevocationsCsr(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean existe(String id) {
        Integer total = jdbc.queryForObject("select count(*) from revocation_csr where id = ?", Integer.class, id);
        return total != null && total > 0;
    }

    public void ajouter(String id, long expiration, long maintenant) {
        jdbc.update("delete from revocation_csr where expiration <= ?", maintenant);
        try {
            jdbc.update("insert into revocation_csr (id, expiration) values (?, ?)", id, expiration);
        } catch (DuplicateKeyException ignore) {
            // Des deconnexions concurrentes revoquent le meme jeton une seule fois.
        }
    }
}
