package radio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import radio.model.storage.audio.Album;
import radio.model.storage.audio.Track;

@Repository
public interface TrackRepository extends JpaRepository<Track, Long> {

	@Query(value = "SELECT * FROM track WHERE TRUE ORDER BY RANDOM() LIMIT 100", nativeQuery = true)
	List<Track> getRandomTracks();
	
	Track findFirstById(long id);
	List<Track> findByAlbum(Album album);
	List<Track> findByAlbumIdOrderByNumber(long id);
	Long countByArtistId(Long artistId);
	List<Track> findByAlbumUploadedByOrderByAlbumTitleAscNumberAsc(String uploadedBy);
}