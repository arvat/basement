package radio.model.storage.audio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.Data;

@Entity
@Table(name="genre")
@Data
public class Genre {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "genre_sequence")
	@SequenceGenerator(name = "genre_sequence", sequenceName = "genre_sequence", allocationSize = 1)
    private long id;
	
    private String title;
}
