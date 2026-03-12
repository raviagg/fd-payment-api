package com.fd.payment.interfaces.domain

/** Domain model representing the inbound payment event payload. */
final case class PaymentEvent(
  /** Unique identifier provided by the upstream producer. */
  eventId: String,
  /** Business event type such as PAYMENT_AUTHORIZED. */
  eventType: String,
  /** RFC3339 UTC timestamp for when the event occurred. */
  occurredAt: String,
  /** Merchant information associated with the payment. */
  merchant: Merchant,
  /** Payment details including amount and method. */
  payment: Payment,
  /** Customer context required by downstream fraud systems. */
  customer: Customer,
  /** Free-form metadata about source and channel. */
  metadata: EventMetadata
)

/** Merchant identity and classification. */
final case class Merchant(
  /** Merchant identifier from upstream systems. */
  merchantId: String,
  /** Merchant display name. */
  name: String,
  /** Merchant category code (MCC). */
  categoryCode: String,
  /** Merchant country (ISO-3166 alpha-2). */
  country: String
)

/** Payment identifiers and method details. */
final case class Payment(
  /** Payment identifier. */
  paymentId: String,
  /** Order identifier, if available. */
  orderId: String,
  /** Monetary amount in minor units (e.g., cents). */
  amount: Amount,
  /** Payment method details (e.g., card). */
  method: Method
)

/** Monetary value in minor units with currency. */
final case class Amount(
  /** Amount in minor units (e.g., 1299 == $12.99). */
  value: Long,
  /** ISO-4217 currency code (e.g., USD). */
  currency: String
)

/** Payment method specifics; card details are partial only. */
final case class Method(
  /** Method type such as CARD. */
  `type`: String,
  /** Card BIN (first 6). */
  cardBin: String,
  /** Card last 4 digits. */
  cardLast4: String
)

/** Customer identity and device/network context. */
final case class Customer(
  /** Customer identifier from upstream system. */
  customerId: String,
  /** Hashed email address (never raw). */
  emailHash: String,
  /** Client IP address. */
  ipAddress: String,
  /** Device identifier used by fraud models. */
  deviceId: String
)

/** Event metadata passed through for analytics and tracing. */
final case class EventMetadata(
  /** Channel of origination (e.g., WEB, MOBILE). */
  channel: String,
  /** Name of the source system emitting the event. */
  sourceSystem: String
)
