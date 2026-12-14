class WebServerStartupException(Exception):
    def __init__(self, message: str, cause=None):
        super().__init__(message)
        self.cause = cause
