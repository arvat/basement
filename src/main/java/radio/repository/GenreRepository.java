package radio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import radio.model.storage.audio.Genre;

@Repository
public interface GenreRepository extends JpaRepository<Genre, Long> {
	Genre findFirstByTitle(String title);
}