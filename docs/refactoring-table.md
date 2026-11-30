| Class name | Code smell | Pattern/Refactoring |
|---|---|---|
| Booking | Redundant if | Simplify Conditional expression |
| Booking | Many reasons to change| Extract method |
| EventItemReader| Many reasons to change(split lines ,handles files) ,SRP violated | Extract the parsing logic into a new eventLineparser class ,and eventItemReader(files) |
| HandlingEvent |2 constructors | FactoryMethod and static factories like withVoyage,withoutVoyage|
| HandlingEvent |(getSummary & toString) | Extract method |
| CargoStatusDtoAssembler |Many cases for switch on the status of transport,violates IS and DI | Create a common Interface ,with status implementing this one |
| CargoStatusDtoAssembler |Many if/else for activity check|  Extract method/Move method |
| TrackingEventsDtoAssembler, CargoTrackingViewAdapter.HandlingEventViewAdapter |Duplicated switch on event type with the same strings|  Extract Class/Move Method into the shared class |
| CargoStatusDtoAssembler, CargoTrackingViewAdapter |Duplicated getStatusText()|  Extract the method |
| Tracking classes(all three) |Magic strings:"?",[Unknown]..|  Replace Magic string with constant |
| RealTimeCargoTRackingViewAdapter ||  Replace Magic string with constant |




