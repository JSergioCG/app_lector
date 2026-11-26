# App Lector CE — Canon (System Bible)

Esta carpeta es la especificación canónica del sistema. Cualquier contradicción
entre otros documentos del repo y este canon se resuelve a favor del canon.

Ver [.specify/memory/constitution.md](../../.specify/memory/constitution.md)
para las reglas que rigen qué puede y qué no puede aparecer aquí.

## Índice

1. [Visión general del sistema](overview.md) — propósito, operadores, flujo de alto nivel.
2. [Dominio y vocabulario](domain.md) — objetos del dominio visibles al operador y sus relaciones.
3. [Contrato con el backend](backend-contract.md) — qué consume el APK, bajo qué protocolo, con qué autenticación.
4. [Flujo de interacción del operador](ui-flow.md) — pantallas, estados y errores distinguibles.
5. [Configuración por terminal](configuration.md) — qué puede configurar el instalador/operador sin reinstalar el APK.
6. [Restricciones de seguridad](security.md) — manejo de token, red y material sensible.

## Convenciones

- Texto en español.
- Los documentos del canon se refieren entre sí por path exacto, nunca por descripción vaga.
- Los cambios al canon se hacen solo mediante los flujos SpecKit (drift workflow) definidos en la constitución.
