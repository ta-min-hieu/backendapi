
package com.ringme.superapp.soap.reg.vas.v2;

import javax.xml.bind.JAXBElement;
import javax.xml.bind.annotation.XmlElementDecl;
import javax.xml.bind.annotation.XmlRegistry;
import javax.xml.namespace.QName;


/**
 * This object contains factory methods for each 
 * Java content interface and Java element interface 
 * generated in the com.ringme.lumitel.soap.reg.vas.v2 package. 
 * <p>An ObjectFactory allows you to programatically 
 * construct new instances of the Java representation 
 * for XML content. The Java representation of XML 
 * content can consist of schema derived interfaces 
 * and classes representing the binding of schema 
 * type definitions, element declarations and model 
 * groups.  Factory methods for each of these are 
 * provided in this class.
 * 
 */
@XmlRegistry
public class ObjectFactory {

    private final static QName _TestWebService_QNAME = new QName("http://process.ws.call.viettel.com/", "testWebService");
    private final static QName _UnregisterData_QNAME = new QName("http://process.ws.call.viettel.com/", "unregisterData");
    private final static QName _RegisterDataResponse_QNAME = new QName("http://process.ws.call.viettel.com/", "registerDataResponse");
    private final static QName _TestWebServiceResponse_QNAME = new QName("http://process.ws.call.viettel.com/", "testWebServiceResponse");
    private final static QName _RegisterData_QNAME = new QName("http://process.ws.call.viettel.com/", "registerData");
    private final static QName _UnregisterDataResponse_QNAME = new QName("http://process.ws.call.viettel.com/", "unregisterDataResponse");

    /**
     * Create a new ObjectFactory that can be used to create new instances of schema derived classes for package: com.ringme.lumitel.soap.reg.vas.v2
     * 
     */
    public ObjectFactory() {
    }

    /**
     * Create an instance of {@link RegisterData }
     * 
     */
    public RegisterData createRegisterData() {
        return new RegisterData();
    }

    /**
     * Create an instance of {@link UnregisterDataResponse }
     * 
     */
    public UnregisterDataResponse createUnregisterDataResponse() {
        return new UnregisterDataResponse();
    }

    /**
     * Create an instance of {@link UnregisterData }
     * 
     */
    public UnregisterData createUnregisterData() {
        return new UnregisterData();
    }

    /**
     * Create an instance of {@link TestWebServiceResponse }
     * 
     */
    public TestWebServiceResponse createTestWebServiceResponse() {
        return new TestWebServiceResponse();
    }

    /**
     * Create an instance of {@link Response }
     * 
     */
    public Response createResponse() {
        return new Response();
    }

    /**
     * Create an instance of {@link RegisterDataResponse }
     * 
     */
    public RegisterDataResponse createRegisterDataResponse() {
        return new RegisterDataResponse();
    }

    /**
     * Create an instance of {@link TestWebService }
     * 
     */
    public TestWebService createTestWebService() {
        return new TestWebService();
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link TestWebService }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://process.ws.call.viettel.com/", name = "testWebService")
    public JAXBElement<TestWebService> createTestWebService(TestWebService value) {
        return new JAXBElement<TestWebService>(_TestWebService_QNAME, TestWebService.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link UnregisterData }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://process.ws.call.viettel.com/", name = "unregisterData")
    public JAXBElement<UnregisterData> createUnregisterData(UnregisterData value) {
        return new JAXBElement<UnregisterData>(_UnregisterData_QNAME, UnregisterData.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link RegisterDataResponse }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://process.ws.call.viettel.com/", name = "registerDataResponse")
    public JAXBElement<RegisterDataResponse> createRegisterDataResponse(RegisterDataResponse value) {
        return new JAXBElement<RegisterDataResponse>(_RegisterDataResponse_QNAME, RegisterDataResponse.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link TestWebServiceResponse }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://process.ws.call.viettel.com/", name = "testWebServiceResponse")
    public JAXBElement<TestWebServiceResponse> createTestWebServiceResponse(TestWebServiceResponse value) {
        return new JAXBElement<TestWebServiceResponse>(_TestWebServiceResponse_QNAME, TestWebServiceResponse.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link RegisterData }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://process.ws.call.viettel.com/", name = "registerData")
    public JAXBElement<RegisterData> createRegisterData(RegisterData value) {
        return new JAXBElement<RegisterData>(_RegisterData_QNAME, RegisterData.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link UnregisterDataResponse }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://process.ws.call.viettel.com/", name = "unregisterDataResponse")
    public JAXBElement<UnregisterDataResponse> createUnregisterDataResponse(UnregisterDataResponse value) {
        return new JAXBElement<UnregisterDataResponse>(_UnregisterDataResponse_QNAME, UnregisterDataResponse.class, null, value);
    }

}
