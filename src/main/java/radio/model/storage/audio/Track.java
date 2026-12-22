package radio.model.storage.audio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Data;
import radio.model.storage.Resource;

@Entity
@Table(name = "track")
@Data
public class Track {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "track_sequence")
	@SequenceGenerator(name = "track_sequence", sequenceName = "track_sequence", allocationSize = 1)
    private long id;

	private Integer number;
	
	private String comment;
	
	@ManyToOne(fetch=FetchType.LAZY, cascade=CascadeType.MERGE)
    @JoinColumn(name="albumId")
    private Album album;
	
	@ManyToOne(fetch=FetchType.EAGER, cascade=CascadeType.MERGE)
    @JoinColumn(name="artistId")
	private Artist artist;
	
    private String title;
		
	@ManyToOne(fetch=FetchType.EAGER, cascade=CascadeType.REMOVE)
    @JoinColumn(name="resourceId")
    private Resource resource;
	
	private String disc;
}