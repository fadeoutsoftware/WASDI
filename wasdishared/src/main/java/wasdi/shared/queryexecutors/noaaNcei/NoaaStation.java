package wasdi.shared.queryexecutors.noaaNcei;

public class NoaaStation {
    private String id;
    private double latitude;
    private double longitude;
    private String state;
    private String name;

    public NoaaStation(String id, double latitude, double longitude, String state, String name) {
        this.id = id;
        this.latitude = latitude;
        this.longitude = longitude;
        this.state = state;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return "NoaaStation{" +
                "id='" + id + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", state='" + state + '\'' +
                ", name='" + name + '\'' +
                '}';
    }
}
