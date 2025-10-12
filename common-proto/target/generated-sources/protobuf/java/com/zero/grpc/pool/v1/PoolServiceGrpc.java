package com.zero.grpc.pool.v1;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.61.0)",
    comments = "Source: services/pool.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class PoolServiceGrpc {

  private PoolServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "zero.pool.v1.PoolService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<com.zero.grpc.pool.v1.PlaceBetRequest,
      com.zero.grpc.pool.v1.PlaceBetResponse> getPlaceBetMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "PlaceBet",
      requestType = com.zero.grpc.pool.v1.PlaceBetRequest.class,
      responseType = com.zero.grpc.pool.v1.PlaceBetResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.zero.grpc.pool.v1.PlaceBetRequest,
      com.zero.grpc.pool.v1.PlaceBetResponse> getPlaceBetMethod() {
    io.grpc.MethodDescriptor<com.zero.grpc.pool.v1.PlaceBetRequest, com.zero.grpc.pool.v1.PlaceBetResponse> getPlaceBetMethod;
    if ((getPlaceBetMethod = PoolServiceGrpc.getPlaceBetMethod) == null) {
      synchronized (PoolServiceGrpc.class) {
        if ((getPlaceBetMethod = PoolServiceGrpc.getPlaceBetMethod) == null) {
          PoolServiceGrpc.getPlaceBetMethod = getPlaceBetMethod =
              io.grpc.MethodDescriptor.<com.zero.grpc.pool.v1.PlaceBetRequest, com.zero.grpc.pool.v1.PlaceBetResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "PlaceBet"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.pool.v1.PlaceBetRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.pool.v1.PlaceBetResponse.getDefaultInstance()))
              .setSchemaDescriptor(new PoolServiceMethodDescriptorSupplier("PlaceBet"))
              .build();
        }
      }
    }
    return getPlaceBetMethod;
  }

  private static volatile io.grpc.MethodDescriptor<com.zero.grpc.pool.v1.GetPoolStateRequest,
      com.zero.grpc.pool.v1.GetPoolStateResponse> getGetPoolStateMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "GetPoolState",
      requestType = com.zero.grpc.pool.v1.GetPoolStateRequest.class,
      responseType = com.zero.grpc.pool.v1.GetPoolStateResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.zero.grpc.pool.v1.GetPoolStateRequest,
      com.zero.grpc.pool.v1.GetPoolStateResponse> getGetPoolStateMethod() {
    io.grpc.MethodDescriptor<com.zero.grpc.pool.v1.GetPoolStateRequest, com.zero.grpc.pool.v1.GetPoolStateResponse> getGetPoolStateMethod;
    if ((getGetPoolStateMethod = PoolServiceGrpc.getGetPoolStateMethod) == null) {
      synchronized (PoolServiceGrpc.class) {
        if ((getGetPoolStateMethod = PoolServiceGrpc.getGetPoolStateMethod) == null) {
          PoolServiceGrpc.getGetPoolStateMethod = getGetPoolStateMethod =
              io.grpc.MethodDescriptor.<com.zero.grpc.pool.v1.GetPoolStateRequest, com.zero.grpc.pool.v1.GetPoolStateResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "GetPoolState"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.pool.v1.GetPoolStateRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.pool.v1.GetPoolStateResponse.getDefaultInstance()))
              .setSchemaDescriptor(new PoolServiceMethodDescriptorSupplier("GetPoolState"))
              .build();
        }
      }
    }
    return getGetPoolStateMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static PoolServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<PoolServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<PoolServiceStub>() {
        @java.lang.Override
        public PoolServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new PoolServiceStub(channel, callOptions);
        }
      };
    return PoolServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static PoolServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<PoolServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<PoolServiceBlockingStub>() {
        @java.lang.Override
        public PoolServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new PoolServiceBlockingStub(channel, callOptions);
        }
      };
    return PoolServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static PoolServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<PoolServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<PoolServiceFutureStub>() {
        @java.lang.Override
        public PoolServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new PoolServiceFutureStub(channel, callOptions);
        }
      };
    return PoolServiceFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void placeBet(com.zero.grpc.pool.v1.PlaceBetRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.pool.v1.PlaceBetResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getPlaceBetMethod(), responseObserver);
    }

    /**
     */
    default void getPoolState(com.zero.grpc.pool.v1.GetPoolStateRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.pool.v1.GetPoolStateResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getGetPoolStateMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service PoolService.
   */
  public static abstract class PoolServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return PoolServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service PoolService.
   */
  public static final class PoolServiceStub
      extends io.grpc.stub.AbstractAsyncStub<PoolServiceStub> {
    private PoolServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected PoolServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new PoolServiceStub(channel, callOptions);
    }

    /**
     */
    public void placeBet(com.zero.grpc.pool.v1.PlaceBetRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.pool.v1.PlaceBetResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getPlaceBetMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void getPoolState(com.zero.grpc.pool.v1.GetPoolStateRequest request,
        io.grpc.stub.StreamObserver<com.zero.grpc.pool.v1.GetPoolStateResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getGetPoolStateMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service PoolService.
   */
  public static final class PoolServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<PoolServiceBlockingStub> {
    private PoolServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected PoolServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new PoolServiceBlockingStub(channel, callOptions);
    }

    /**
     */
    public com.zero.grpc.pool.v1.PlaceBetResponse placeBet(com.zero.grpc.pool.v1.PlaceBetRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getPlaceBetMethod(), getCallOptions(), request);
    }

    /**
     */
    public com.zero.grpc.pool.v1.GetPoolStateResponse getPoolState(com.zero.grpc.pool.v1.GetPoolStateRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getGetPoolStateMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service PoolService.
   */
  public static final class PoolServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<PoolServiceFutureStub> {
    private PoolServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected PoolServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new PoolServiceFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<com.zero.grpc.pool.v1.PlaceBetResponse> placeBet(
        com.zero.grpc.pool.v1.PlaceBetRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getPlaceBetMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<com.zero.grpc.pool.v1.GetPoolStateResponse> getPoolState(
        com.zero.grpc.pool.v1.GetPoolStateRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getGetPoolStateMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_PLACE_BET = 0;
  private static final int METHODID_GET_POOL_STATE = 1;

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
        case METHODID_PLACE_BET:
          serviceImpl.placeBet((com.zero.grpc.pool.v1.PlaceBetRequest) request,
              (io.grpc.stub.StreamObserver<com.zero.grpc.pool.v1.PlaceBetResponse>) responseObserver);
          break;
        case METHODID_GET_POOL_STATE:
          serviceImpl.getPoolState((com.zero.grpc.pool.v1.GetPoolStateRequest) request,
              (io.grpc.stub.StreamObserver<com.zero.grpc.pool.v1.GetPoolStateResponse>) responseObserver);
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
          getPlaceBetMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.zero.grpc.pool.v1.PlaceBetRequest,
              com.zero.grpc.pool.v1.PlaceBetResponse>(
                service, METHODID_PLACE_BET)))
        .addMethod(
          getGetPoolStateMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.zero.grpc.pool.v1.GetPoolStateRequest,
              com.zero.grpc.pool.v1.GetPoolStateResponse>(
                service, METHODID_GET_POOL_STATE)))
        .build();
  }

  private static abstract class PoolServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    PoolServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return com.zero.grpc.pool.v1.Pool.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("PoolService");
    }
  }

  private static final class PoolServiceFileDescriptorSupplier
      extends PoolServiceBaseDescriptorSupplier {
    PoolServiceFileDescriptorSupplier() {}
  }

  private static final class PoolServiceMethodDescriptorSupplier
      extends PoolServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    PoolServiceMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (PoolServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new PoolServiceFileDescriptorSupplier())
              .addMethod(getPlaceBetMethod())
              .addMethod(getGetPoolStateMethod())
              .build();
        }
      }
    }
    return result;
  }
}
