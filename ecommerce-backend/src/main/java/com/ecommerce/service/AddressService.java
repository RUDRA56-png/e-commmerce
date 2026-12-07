package com.ecommerce.service;

import com.ecommerce.dto.ShopDtos.*;
import com.ecommerce.entity.*;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.AddressRepository;
import com.ecommerce.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {
    private final AddressRepository addresses; private final CurrentUser currentUser;
    public AddressService(AddressRepository a, CurrentUser c) { addresses = a; currentUser = c; }

    @Transactional(readOnly = true)
    public List<AddressResponse> list() { return addresses.findByUserIdOrderByDefaultAddressDescIdDesc(currentUser.get().getId()).stream().map(AddressResponse::from).toList(); }

    private void fill(Address a, AddressRequest r) {
        a.setFullName(r.fullName().trim()); a.setMobile(r.mobile()); a.setHouseNumber(r.houseNumber().trim());
        a.setStreet(r.street().trim()); a.setCity(r.city().trim()); a.setState(r.state().trim()); a.setPinCode(r.pinCode());
        a.setCountry(r.country() == null || r.country().isBlank() ? "India" : r.country().trim());
    }

    private void makeDefault(User u, Address target) {
        addresses.findByUserIdOrderByDefaultAddressDescIdDesc(u.getId()).forEach(x -> x.setDefaultAddress(x.getId().equals(target.getId())));
    }

    @Transactional
    public AddressResponse create(AddressRequest r) {
        User u = currentUser.get();
        boolean first = addresses.countByUserId(u.getId()) == 0;
        Address a = new Address(); a.setUser(u); fill(a, r);
        a = addresses.saveAndFlush(a);
        if (first || r.defaultAddress()) makeDefault(u, a);
        return AddressResponse.from(a);
    }

    @Transactional
    public AddressResponse update(Long id, AddressRequest r) {
        User u = currentUser.get();
        Address a = addresses.findByIdAndUserId(id, u.getId()).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        fill(a, r);
        if (r.defaultAddress()) makeDefault(u, a);
        return AddressResponse.from(a);
    }

    @Transactional
    public AddressResponse setDefault(Long id) {
        User u = currentUser.get();
        Address a = addresses.findByIdAndUserId(id, u.getId()).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        makeDefault(u, a);
        return AddressResponse.from(a);
    }

    @Transactional
    public void delete(Long id) {
        User u = currentUser.get();
        Address a = addresses.findByIdAndUserId(id, u.getId()).orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        boolean wasDefault = a.isDefaultAddress();
        addresses.delete(a); addresses.flush();
        if (wasDefault) addresses.findByUserIdOrderByDefaultAddressDescIdDesc(u.getId()).stream().findFirst().ifPresent(x -> x.setDefaultAddress(true));
    }
}
