package interfaces;

import java.time.LocalDateTime;


// Shared contract for timestamped records that provide a short text summary
public interface Record extends ID {

    LocalDateTime getCreatedAt();

    String getSummary();

}
