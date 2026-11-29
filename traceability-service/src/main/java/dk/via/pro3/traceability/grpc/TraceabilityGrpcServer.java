package dk.via.pro3.traceability.grpc;

import dk.via.pro3.slaughterhouse.generated.GetAnimalsByProductRequest;
import dk.via.pro3.slaughterhouse.generated.GetAnimalsByProductResponse;
import dk.via.pro3.slaughterhouse.generated.GetProductsByAnimalRequest;
import dk.via.pro3.slaughterhouse.generated.GetProductsByAnimalResponse;
import dk.via.pro3.slaughterhouse.generated.Product;
import dk.via.pro3.slaughterhouse.generated.SlaughterhouseServiceGrpc;
import dk.via.pro3.traceability.model.TraceProduct;
import dk.via.pro3.traceability.service.TraceabilityService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class TraceabilityGrpcServer extends SlaughterhouseServiceGrpc.SlaughterhouseServiceImplBase {
    private final TraceabilityService service;
    public TraceabilityGrpcServer(TraceabilityService service) { this.service = service; }

    @Override public void getAnimalsByProduct(GetAnimalsByProductRequest request, StreamObserver<GetAnimalsByProductResponse> observer) {
        var animals = service.getAnimalsByProduct(request.getProductId());
        if (animals.isEmpty()) { observer.onError(Status.NOT_FOUND.withDescription("Product with id [%d] not found".formatted(request.getProductId())).asRuntimeException()); return; }
        observer.onNext(GetAnimalsByProductResponse.newBuilder().addAllRegistrationNumbers(animals).build()); observer.onCompleted();
    }

    @Override public void getProductsByAnimal(GetProductsByAnimalRequest request, StreamObserver<GetProductsByAnimalResponse> observer) {
        var response = GetProductsByAnimalResponse.newBuilder();
        for (TraceProduct product : service.getProductsByAnimal(request.getRegistrationNumber())) response.addProducts(toProto(product));
        observer.onNext(response.build()); observer.onCompleted();
    }

    private static Product toProto(TraceProduct record) {
        return Product.newBuilder().setProductId(record.getProductId()).setName(record.getName()).setProductType(record.getProductType()).setPackagedDate(record.getPackagedDate().toString()).build();
    }
}