package com.zero.grpc.wagering.v1;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.61.0)",
    comments = "Source: services/wagering.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class WageringServiceGrpc {

  private WageringServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "zero.wagering.v1.WageringService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<com.zero.grpc.wagering.v1.PlaceInternalBetRequest,
      com.zero.grpc.wagering.v1.PlaceInternalBetResponse> getPlaceInternalBetMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "PlaceInternalBet",
      requestType = com.zero.grpc.wagering.v1.PlaceInternalBetRequest.class,
      responseType = com.zero.grpc.wagering.v1.PlaceInternalBetResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.zero.grpc.wagering.v1.PlaceInternalBetRequest,
      com.zero.grpc.wagering.v1.PlaceInternalBetResponse> getPlaceInternalBetMethod() {
    io.grpc.MethodDescriptor<com.zero.grpc.wagering.v1.PlaceInternalBetRequest, com.zero.grpc.wagering.v1.PlaceInternalBetResponse> getPlaceInternalBetMethod;
    if ((getPlaceInternalBetMethod = WageringServiceGrpc.getPlaceInternalBetMethod) == null) {
      synchronized (WageringServiceGrpc.class) {
        if ((getPlaceInternalBetMethod = WageringServiceGrpc.getPlaceInternalBetMethod) == null) {
          WageringServiceGrpc.getPlaceInternalBetMethod = getPlaceInternalBetMethod =
              io.grpc.MethodDescriptor.<com.zero.grpc.wagering.v1.PlaceInternalBetRequest, com.zero.grpc.wagering.v1.PlaceInternalBetResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "PlaceInternalBet"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.wagering.v1.PlaceInternalBetRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.wagering.v1.PlaceInternalBetResponse.getDefaultInstance()))
              .setSchemaDescriptor(new WageringServiceMethodDescriptorSupplier("PlaceInternalBet"))
              .build();
        }
      }
    }
    return getPlaceInternalBetMethod;
  }

  private static volatile io.grpc.MethodDescriptor<com.zero.grpc.wagering.v1.GetTicketRequest,
      com.zero.grpc.wagering.v1.GetTicketResponse> getGetTicketMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "GetTicket",
      requestType = com.zero.grpc.wagering.v1.GetTicketRequest.class,
      responseType = com.zero.grpc.wagering.v1.GetTicketResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.zero.grpc.wagering.v1.GetTicketRequest,
      com.zero.grpc.wagering.v1.GetTicketResponse> getGetTicketMethod() {
    io.grpc.MethodDescriptor<com.zero.grpc.wagering.v1.GetTicketRequest, com.zero.grpc.wagering.v1.GetTicketResponse> getGetTicketMethod;
    if ((getGetTicketMethod = WageringServiceGrpc.getGetTicketMethod) == null) {
      synchronized (WageringServiceGrpc.class) {
        if ((getGetTicketMethod = WageringServiceGrpc.getGetTicketMethod) == null) {
          WageringServiceGrpc.getGetTicketMethod = getGetTicketMethod =
              io.grpc.MethodDescriptor.<com.zero.grpc.wagering.v1.GetTicketRequest, com.zero.grpc.wagering.v1.GetTicketResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "GetTicket"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.wagering.v1.GetTicketRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.wagering.v1.GetTicketResponse.getDefaultInstance()))
              .setSchemaDescriptor(new WageringServiceMethodDescriptorSupplier("GetTicket"))
              .build();
        }
      }
    }
    return getGetTicketMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static WageringServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<WageringServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<WageringServiceStub>() {
        @java.lang.Override
        public WageringServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new WageringServiceStub(channel, callOptions);
        }
      };
    return WageringServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static WageringServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<WageringServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<WageringServiceBlockingStub>() {
        @java.lang.Override
        public WageringServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new WageringServiceBlockingStub(channel, callOptions);
        }
      };
    return WageringServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static WageringServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<WageringServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<WageringServiceFutureStub>() {
        @java.lang.Override
        public WageringServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new WageringServiceFutureStub(channel, callOptions);
        }
      };
    return WageringServiceFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     * <pre>
     * Place a bet initiated by an internal workflow (e.g., roll bet reinvestment).
     * </pre>
     */
    default void placeInternalBet(com.zero.grpc.wagering.v1.PlaceInternalBetRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.wagering.v1.PlaceInternalBetResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getPlaceInternalBetMethod(), responseObserver);
    }

    /**
     * <pre>
     * Retrieve an adjudicated ticket with bet outcomes.
     * </pre>
     */
    default void getTicket(com.zero.grpc.wagering.v1.GetTicketRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.wagering.v1.GetTicketResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getGetTicketMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service WageringService.
   */
  public static abstract class WageringServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return WageringServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service WageringService.
   */
  public static final class WageringServiceStub
      extends io.grpc.stub.AbstractAsyncStub<WageringServiceStub> {
    private WageringServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected WageringServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new WageringServiceStub(channel, callOptions);
    }

    /**
     * <pre>
     * Place a bet initiated by an internal workflow (e.g., roll bet reinvestment).
     * </pre>
     */
    public void placeInternalBet(com.zero.grpc.wagering.v1.PlaceInternalBetRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.wagering.v1.PlaceInternalBetResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getPlaceInternalBetMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     * <pre>
     * Retrieve an adjudicated ticket with bet outcomes.
     * </pre>
     */
    public void getTicket(com.zero.grpc.wagering.v1.GetTicketRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.wagering.v1.GetTicketResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getGetTicketMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service WageringService.
   */
  public static final class WageringServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<WageringServiceBlockingStub> {
    private WageringServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected WageringServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new WageringServiceBlockingStub(channel, callOptions);
    }

    /**
     * <pre>
     * Place a bet initiated by an internal workflow (e.g., roll bet reinvestment).
     * </pre>
     */
    public com.zero.grpc.wagering.v1.PlaceInternalBetResponse placeInternalBet(com.zero.grpc.wagering.v1.PlaceInternalBetRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getPlaceInternalBetMethod(), getCallOptions(), request);
    }

    /**
     * <pre>
     * Retrieve an adjudicated ticket with bet outcomes.
     * </pre>
     */
    public com.zero.grpc.wagering.v1.GetTicketResponse getTicket(com.zero.grpc.wagering.v1.GetTicketRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getGetTicketMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service WageringService.
   */
  public static final class WageringServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<WageringServiceFutureStub> {
    private WageringServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected WageringServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new WageringServiceFutureStub(channel, callOptions);
    }

    /**
     * <pre>
     * Place a bet initiated by an internal workflow (e.g., roll bet reinvestment).
     * </pre>
     */
    public com.google.common.util.concurrent.ListenableFuture<com.zero.grpc.wagering.v1.PlaceInternalBetResponse> placeInternalBet(
        com.zero.grpc.wagering.v1.PlaceInternalBetRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getPlaceInternalBetMethod(), getCallOptions()), request);
    }

    /**
     * <pre>
     * Retrieve an adjudicated ticket with bet outcomes.
     * </pre>
     */
    public com.google.common.util.concurrent.ListenableFuture<com.zero.grpc.wagering.v1.GetTicketResponse> getTicket(
        com.zero.grpc.wagering.v1.GetTicketRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getGetTicketMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_PLACE_INTERNAL_BET = 0;
  private static final int METHODID_GET_TICKET = 1;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_PLACE_INTERNAL_BET:
          serviceImpl.placeInternalBet((com.zero.grpc.wagering.v1.PlaceInternalBetRequest) request,
              (io.grpc.stub.StreamObserver<com.zero.grpc.wagering.v1.PlaceInternalBetResponse>) responseObserver);
          break;
        case METHODID_GET_TICKET:
          serviceImpl.getTicket((com.zero.grpc.wagering.v1.GetTicketRequest) request,
              (io.grpc.stub.StreamObserver<com.zero.grpc.wagering.v1.GetTicketResponse>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getPlaceInternalBetMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.zero.grpc.wagering.v1.PlaceInternalBetRequest,
              com.zero.grpc.wagering.v1.PlaceInternalBetResponse>(
                service, METHODID_PLACE_INTERNAL_BET)))
        .addMethod(
          getGetTicketMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.zero.grpc.wagering.v1.GetTicketRequest,
              com.zero.grpc.wagering.v1.GetTicketResponse>(
                service, METHODID_GET_TICKET)))
        .build();
  }

  private static abstract class WageringServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    WageringServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return com.zero.grpc.wagering.v1.Wagering.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("WageringService");
    }
  }

  private static final class WageringServiceFileDescriptorSupplier
      extends WageringServiceBaseDescriptorSupplier {
    WageringServiceFileDescriptorSupplier() {}
  }

  private static final class WageringServiceMethodDescriptorSupplier
      extends WageringServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    WageringServiceMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (WageringServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new WageringServiceFileDescriptorSupplier())
              .addMethod(getPlaceInternalBetMethod())
              .addMethod(getGetTicketMethod())
              .build();
        }
      }
    }
    return result;
  }
}
