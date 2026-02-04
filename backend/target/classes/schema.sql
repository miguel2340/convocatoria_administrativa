                        -- Tabla para refresh tokens (hashados) si aún no existe (SQL Server)
                        IF NOT EXISTS (SELECT 1 FROM sys.objects WHERE object_id = OBJECT_ID(N'[dbo].[refresh_tokens]') AND type = N'U')
                        BEGIN
                            CREATE TABLE [dbo].[refresh_tokens] (
                                [id] UNIQUEIDENTIFIER NOT NULL CONSTRAINT PK_refresh_tokens PRIMARY KEY DEFAULT NEWID(),
                                [user_id] INT NOT NULL,
                                [token_hash] VARCHAR(255) NOT NULL UNIQUE,
                                [expires_at] DATETIMEOFFSET NOT NULL,
                                [revoked_at] DATETIMEOFFSET NULL,
                                [issued_ip] VARCHAR(45) NULL,
                                [user_agent] VARCHAR(200) NULL,
                                CONSTRAINT fk_refresh_user FOREIGN KEY ([user_id]) REFERENCES [dbo].[usuarios]([id])
                            );
                        END;
