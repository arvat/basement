package radio.model.storage.audio.wamp;

import lombok.Data;

@Data
public class WampWrapper {

	MetaData metaData;
	String url;
	int duration;
}
