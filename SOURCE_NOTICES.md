# Source notices

Original license and copyright notices retained from source comments. Component license files remain in their original locations.

## Notice 1

Applies to:

- `relay/Protocol/common/src/main/java/org/cloudburstmc/protocol/common/util/Preconditions.java`

```text
/*
 * Copyright (C) 2007 The Guava Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
```

## Notice 2

Applies to:

- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/proxy/ProxyChannel.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/proxy/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakChannel.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakChannelFactory.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakChannelPipeline.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakChildChannel.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakClientChannel.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakConstants.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakDisconnectReason.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakEvent.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakOfflineState.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakPing.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakPong.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakPriority.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakReliability.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakServerChannel.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakSlidingWindow.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/RakState.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/DefaultRakClientConfig.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/DefaultRakServerConfig.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/DefaultRakSessionConfig.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/RakChannelConfig.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/RakChannelMetrics.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/RakChannelOption.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/RakServerChannelConfig.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/packet/EncapsulatedPacket.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/packet/RakDatagramPacket.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/packet/RakMessage.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/packet/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/AdvancedChannelInboundHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/ProxyInboundRouter.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/ProxyOutboundRouter.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/client/RakClientOfflineHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/client/RakClientOnlineInitialHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/client/RakClientProxyRouteHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/client/RakClientRouteHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/client/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/ConnectedPingHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/ConnectedPongHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/DisconnectNotificationHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/RakAcknowledgeHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/RakDatagramCodec.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/RakSessionCodec.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/UnconnectedPingEncoder.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/UnconnectedPongDecoder.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/UnconnectedPongEncoder.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/RakChildDatagramHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/RakServerOfflineHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/RakServerOnlineInitialHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/RakServerRouteHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/RakServerTailHandler.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/package-info.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/BitQueue.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/FastBinaryMinHeap.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/IntRange.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/RakUtils.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/RoundRobinArray.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/RoundRobinIterator.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/SplitPacketHelper.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/package-info.java`
- `relay/Network/transport-raknet/src/test/java/org/cloudburstmc/netty/BitQueueTests.java`
- `relay/Network/transport-raknet/src/test/java/org/cloudburstmc/netty/RakTests.java`

```text
/*
 * Copyright 2022 CloudburstMC
 *
 * CloudburstMC licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
```

## Notice 3

Applies to:

- `relay/Network/codec-query/build.gradle.kts`
- `relay/Network/codec-rcon/build.gradle.kts`
- `relay/Network/transport-raknet/build.gradle.kts`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/common/RakUnhandledMessagesQueue.java`

```text
/*
 * Copyright 2023 CloudburstMC
 *
 * CloudburstMC licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
```

## Notice 4

Applies to:

- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/RakServerMetrics.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/handler/codec/raknet/server/RakServerRateLimiter.java`

```text
/*
 * Copyright 2024 CloudburstMC
 *
 * CloudburstMC licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
```

## Notice 5

Applies to:

- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/RakServerCookieMode.java`
- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/SipHash.java`

```text
/*
 * Copyright 2025 CloudburstMC
 *
 * CloudburstMC licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
```

## Notice 6

Applies to:

- `relay/Network/transport-raknet/src/test/java/org/cloudburstmc/netty/RakCookieTests.java`

```text
/*
 * Copyright 2025 CloudburstMC
 *
 * CloudburstMC licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
```

## Notice 7

Applies to:

- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/channel/raknet/config/DefaultChannelToServerProxyMetrics.java`

```text
/*
 * Copyright 2026 CloudburstMC
 *
 * CloudburstMC licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
```

## Notice 8

Applies to:

- `relay/Network/transport-raknet/src/main/java/org/cloudburstmc/netty/util/SipHash.java`

```text
/* 
 * SipHash implementation based on the reference SipHash-2-4 implementation at 
 * https://github.com/veorq/SipHash, which is multi-licensed under:
 * CC0-1.0: https://github.com/veorq/SipHash/blob/master/LICENCE_CC0
 * MIT: https://github.com/veorq/SipHash/blob/master/LICENSE_MIT
 * Apache-2.0: https://github.com/veorq/SipHash/blob/master/LICENSE_A2LLVM
 */
```
