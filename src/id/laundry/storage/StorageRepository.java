package id.laundry.storage;

import id.laundry.model.LaundryOrder;
import id.laundry.model.ServiceItem;

import java.io.IOException;
import java.util.List;

public interface StorageRepository {
    List<ServiceItem> loadServices() throws IOException;

    void saveServices(List<ServiceItem> services) throws IOException;

    List<LaundryOrder> loadOrders() throws IOException;

    void saveOrders(List<LaundryOrder> orders) throws IOException;

    boolean isMySql();

    String getStatusLabel();

    String getLocationDescription();
}
