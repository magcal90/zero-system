package com.zero.grpc.settlement.v1;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.61.0)",
    comments = "Source: services/settlement.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class SettlementServiceGrpc {

  private SettlementServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "zero.settlement.v1.SettlementService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<com.zero.grpc.settlement.v1.RollBetLegResult,
      com.zero.grpc.settlement.v1.PublishAck> getPublishRollBetLegResultMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "PublishRollBetLegResult",
      requestType = com.zero.grpc.settlement.v1.RollBetLegResult.class,
      responseType = com.zero.grpc.settlement.v1.PublishAck.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.zero.grpc.settlement.v1.RollBetLegResult,
      com.zero.grpc.settlement.v1.PublishAck> getPublishRollBetLegResultMethod() {
    io.grpc.MethodDescriptor<com.zero.grpc.settlement.v1.RollBetLegResult, com.zero.grpc.settlement.v1.PublishAck> getPublishRollBetLegResultMethod;
    if ((getPublishRollBetLegResultMethod = SettlementServiceGrpc.getPublishRollBetLegResultMethod) == null) {
      synchronized (SettlementServiceGrpc.class) {
        if ((getPublishRollBetLegResultMethod = SettlementServiceGrpc.getPublishRollBetLegResultMethod) == null) {
          SettlementServiceGrpc.getPublishRollBetLegResultMethod = getPublishRollBetLegResultMethod =
              io.grpc.MethodDescriptor.<com.zero.grpc.settlement.v1.RollBetLegResult, com.zero.grpc.settlement.v1.PublishAck>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "PublishRollBetLegResult"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.settlement.v1.RollBetLegResult.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.zero.grpc.settlement.v1.PublishAck.getDefaultInstance()))
              .setSchemaDescriptor(new SettlementServiceMethodDescriptorSupplier("PublishRollBetLegResult"))
              .build();
        }
      }
    }
    return getPublishRollBetLegResultMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static SettlementServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SettlementServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SettlementServiceStub>() {
        @java.lang.Override
        public SettlementServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SettlementServiceStub(channel, callOptions);
        }
      };
    return SettlementServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static SettlementServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SettlementServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SettlementServiceBlockingStub>() {
        @java.lang.Override
        public SettlementServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SettlementServiceBlockingStub(channel, callOptions);
        }
      };
    return SettlementServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static SettlementServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SettlementServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SettlementServiceFutureStub>() {
        @java.lang.Override
        public SettlementServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SettlementServiceFutureStub(channel, callOptions);
        }
      };
    return SettlementServiceFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void publishRollBetLegResult(com.zero.grpc.settlement.v1.RollBetLegResult request,
        io.grpc.stub.StreamObserver<com.zero.grpc.settlement.v1.PublishAck> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getPublishRollBetLegResultMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service SettlementService.
   */
  public static abstract class SettlementServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return SettlementServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service SettlementService.
   */
  public static final class SettlementServiceStub
      extends io.grpc.stub.AbstractAsyncStub<SettlementServiceStub> {
    private SettlementServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SettlementServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SettlementServiceStub(channel, callOptions);
    }

    /**
     */
    public void publishRollBetLegResult(com.zero.grpc.settlement.v1.RollBetLegResult request,
        io.grpc.stub.StreamObserver<com.zero.grpc.settlement.v1.PublishAck> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getPublishRollBetLegResultMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service SettlementService.
   */
  public static final class SettlementServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<SettlementServiceBlockingStub> {
    private SettlementServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SettlementServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SettlementServiceBlockingStub(channel, callOptions);
    }

    /**
     */
    public com.zero.grpc.settlement.v1.PublishAck publishRollBetLegResult(com.zero.grpc.settlement.v1.RollBetLegResult request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getPublishRollBetLegResultMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service SettlementService.
   */
  public static final class SettlementServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<SettlementServiceFutureStub> {
    private SettlementServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SettlementServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SettlementServiceFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<com.zero.grpc.settlement.v1.PublishAck> publishRollBetLegResult(
        com.zero.grpc.settlement.v1.RollBetLegResult request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getPublishRollBetLegResultMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_PUBLISH_ROLL_BET_LEG_RESULT = 0;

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
        case METHODID_PUBLISH_ROLL_BET_LEG_RESULT:
          serviceImpl.publishRollBetLegResult((com.zero.grpc.settlement.v1.RollBetLegResult) request,
              (io.grpc.stub.StreamObserver<com.zero.grpc.settlement.v1.PublishAck>) responseObserver);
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
          getPublishRollBetLegResultMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.zero.grpc.settlement.v1.RollBetLegResult,
              com.zero.grpc.settlement.v1.PublishAck>(
                service, METHODID_PUBLISH_ROLL_BET_LEG_RESULT)))
        .build();
  }

  private static abstract class SettlementServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    SettlementServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return com.zero.grpc.settlement.v1.Settlement.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("SettlementService");
    }
  }

  private static final class SettlementServiceFileDescriptorSupplier
      extends SettlementServiceBaseDescriptorSupplier {
    SettlementServiceFileDescriptorSupplier() {}
  }

  private static final class SettlementServiceMethodDescriptorSupplier
      extends SettlementServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    SettlementServiceMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (SettlementServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new SettlementServiceFileDescriptorSupplier())
              .addMethod(getPublishRollBetLegResultMethod())
              .build();
        }
      }
    }
    return result;
  }
}
