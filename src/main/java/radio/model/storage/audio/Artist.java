package radio.model.storage.audio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.Data;

@Entity
@Table(name="artist")
@Data
public class Artist {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "artist_sequence")
	@SequenceGenerator(name = "artist_sequence", sequenceName = "artist_sequence", allocationSize = 1)
    private long id;
	
	private String name;
}